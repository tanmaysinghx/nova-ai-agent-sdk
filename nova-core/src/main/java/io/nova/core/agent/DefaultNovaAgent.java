package io.nova.core.agent;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.nova.core.exception.NovaException;
import io.nova.core.exception.ToolExecutionException;
import io.nova.core.memory.Memory;
import io.nova.core.metrics.MetricsHook;
import io.nova.core.model.*;
import io.nova.core.provider.LlmProvider;
import io.nova.core.resilience.RateLimiter;
import io.nova.core.resilience.RetryPolicy;
import io.nova.core.tool.Tool;
import io.nova.core.tool.ToolResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

/**
 * Default implementation of NovaAgent.
 * Coordinates conversation memory, LLM provider interaction, tool execution loop,
 * rate limiting, retries, and metrics observation.
 */
public class DefaultNovaAgent implements NovaAgent {

    private static final Logger log = LoggerFactory.getLogger(DefaultNovaAgent.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final int MAX_TOOL_ITERATIONS = 5;

    private final LlmProvider provider;
    private final Memory memory;
    private final Map<String, Tool> toolMap;
    private final String systemPrompt;
    private final RetryPolicy retryPolicy;
    private final RateLimiter rateLimiter;
    private final List<MetricsHook> metricsHooks;

    public DefaultNovaAgent(
            LlmProvider provider,
            Memory memory,
            List<Tool> tools,
            String systemPrompt,
            RetryPolicy retryPolicy,
            RateLimiter rateLimiter,
            List<MetricsHook> metricsHooks
    ) {
        this.provider = Objects.requireNonNull(provider, "LlmProvider must not be null");
        this.memory = memory;
        this.systemPrompt = systemPrompt;
        this.retryPolicy = retryPolicy != null ? retryPolicy : RetryPolicy.noRetry();
        this.rateLimiter = rateLimiter;
        this.metricsHooks = metricsHooks != null ? List.copyOf(metricsHooks) : List.of();

        Map<String, Tool> map = new HashMap<>();
        if (tools != null) {
            tools.forEach(tool -> map.put(tool.name(), tool));
        }
        this.toolMap = Collections.unmodifiableMap(map);
    }

    @Override
    public String chat(String prompt) {
        ChatResponse response = chat(ChatRequest.user(prompt));
        return response.content();
    }

    @Override
    public ChatResponse chat(ChatRequest request) {
        long startTime = System.currentTimeMillis();
        metricsHooks.forEach(hook -> hook.onRequestStart(request));

        try {
            ChatRequest enrichedRequest = prepareRequest(request);

            ChatResponse response = retryPolicy.execute(() -> {
                if (rateLimiter != null) {
                    rateLimiter.acquire();
                }
                return provider.chat(enrichedRequest);
            });

            // Handle memory update for incoming user prompt
            if (memory != null) {
                enrichedRequest.messages().forEach(memory::add);
                if (response.message() != null) {
                    memory.add(response.message());
                }
            }

            // Automated Tool Calling Loop
            int iteration = 0;
            ChatResponse currentResponse = response;
            ChatRequest currentRequest = enrichedRequest;

            while (currentResponse.hasToolCalls() && iteration < MAX_TOOL_ITERATIONS) {
                iteration++;
                log.info("Agent processing {} tool call(s) at iteration {}", currentResponse.toolCalls().size(), iteration);

                List<ChatMessage> nextMessages = new ArrayList<>(currentRequest.messages());
                if (currentResponse.message() != null) {
                    nextMessages.add(currentResponse.message());
                }

                for (ToolCall toolCall : currentResponse.toolCalls()) {
                    long toolStart = System.currentTimeMillis();
                    Tool tool = toolMap.get(toolCall.name());
                    ToolResult result;

                    if (tool == null) {
                        result = ToolResult.failure("Tool [" + toolCall.name() + "] not registered");
                    } else {
                        try {
                            Map<String, Object> inputArgs = parseArgs(toolCall.argumentsJson());
                            result = tool.execute(inputArgs);
                        } catch (Exception e) {
                            log.error("Execution error in tool {}", toolCall.name(), e);
                            result = ToolResult.failure("Execution failed: " + e.getMessage());
                        }
                    }

                    long toolDuration = System.currentTimeMillis() - toolStart;
                    boolean success = result.success();
                    metricsHooks.forEach(hook -> hook.onToolExecuted(toolCall.name(), success, toolDuration));

                    String output = result.success() ? result.result() : ("Error: " + result.errorMessage());
                    ToolResponseMessage toolMsg = ToolResponseMessage.of(toolCall.id(), toolCall.name(), output);
                    nextMessages.add(toolMsg);
                    if (memory != null) {
                        memory.add(toolMsg);
                    }
                }

                currentRequest = ChatRequest.builder()
                        .messages(nextMessages)
                        .model(currentRequest.model())
                        .temperature(currentRequest.temperature())
                        .tools(new ArrayList<>(toolMap.values()))
                        .build();

                ChatRequest finalReq = currentRequest;
                currentResponse = retryPolicy.execute(() -> {
                    if (rateLimiter != null) {
                        rateLimiter.acquire();
                    }
                    return provider.chat(finalReq);
                });

                if (memory != null && currentResponse.message() != null) {
                    memory.add(currentResponse.message());
                }
            }

            long totalDuration = System.currentTimeMillis() - startTime;
            ChatResponse finalResponse = currentResponse;
            metricsHooks.forEach(hook -> hook.onRequestSuccess(request, finalResponse, totalDuration));
            return finalResponse;

        } catch (Exception e) {
            long totalDuration = System.currentTimeMillis() - startTime;
            metricsHooks.forEach(hook -> hook.onRequestError(request, e, totalDuration));
            if (e instanceof NovaException ne) {
                throw ne;
            }
            throw new NovaException("Agent chat execution failed", e);
        }
    }

    @Override
    public StreamResponse stream(String prompt) {
        return stream(ChatRequest.user(prompt));
    }

    @Override
    public StreamResponse stream(ChatRequest request) {
        ChatRequest enrichedRequest = prepareRequest(request);
        if (rateLimiter != null) {
            rateLimiter.acquire();
        }
        Stream<ChatChunk> chunkStream = provider.stream(enrichedRequest);

        // Wrap stream with metrics hook token listener
        Stream<ChatChunk> tappedStream = chunkStream.peek(chunk -> {
            if (chunk.deltaContent() != null && !metricsHooks.isEmpty()) {
                metricsHooks.forEach(h -> h.onTokenReceived(chunk.deltaContent()));
            }
        });

        return new StreamResponse(tappedStream);
    }

    @Override
    public CompletableFuture<String> chatAsync(String prompt) {
        return CompletableFuture.supplyAsync(() -> chat(prompt), Executors.newVirtualThreadPerTaskExecutor());
    }

    private ChatRequest prepareRequest(ChatRequest request) {
        List<ChatMessage> combinedMessages = new ArrayList<>();

        if (systemPrompt != null && !systemPrompt.isBlank()) {
            combinedMessages.add(SystemMessage.of(systemPrompt));
        }

        if (memory != null && !memory.getMessages().isEmpty()) {
            combinedMessages.addAll(memory.getMessages());
        }

        combinedMessages.addAll(request.messages());

        List<Object> combinedTools = new ArrayList<>(request.tools());
        combinedTools.addAll(toolMap.values());

        return ChatRequest.builder()
                .messages(combinedMessages)
                .model(request.model())
                .temperature(request.temperature())
                .topP(request.topP())
                .maxTokens(request.maxTokens())
                .tools(combinedTools)
                .build();
    }

    private Map<String, Object> parseArgs(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            return MAPPER.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            return Map.of("rawInput", json);
        }
    }
}
