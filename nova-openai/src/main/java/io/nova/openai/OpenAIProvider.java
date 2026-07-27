package io.nova.openai;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.nova.core.exception.AuthenticationException;
import io.nova.core.exception.ProviderException;
import io.nova.core.exception.RateLimitException;
import io.nova.core.model.*;
import io.nova.core.provider.LlmProvider;
import io.nova.core.tool.Tool;
import io.nova.core.tool.ToolSpecification;
import io.nova.http.HttpResponseException;
import io.nova.http.NovaHttpClient;
import io.nova.http.SseEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.*;
import java.util.stream.Stream;

/**
 * OpenAI LLM Provider implementation supporting Chat and SSE Streaming.
 */
public class OpenAIProvider implements LlmProvider {

    private static final Logger log = LoggerFactory.getLogger(OpenAIProvider.class);
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private final String apiKey;
    private final String model;
    private final String baseUrl;
    private final NovaHttpClient httpClient;

    public OpenAIProvider(String apiKey, String model, String baseUrl, Duration timeout) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new AuthenticationException("OpenAI API key must be provided");
        }
        this.apiKey = apiKey;
        this.model = model != null && !model.isBlank() ? model : "gpt-4o";
        this.baseUrl = baseUrl != null && !baseUrl.isBlank() ? baseUrl : "https://api.openai.com/v1";
        this.httpClient = NovaHttpClient.create(timeout);
    }

    public static Builder builder(String apiKey) {
        return new Builder(apiKey);
    }

    @Override
    public String providerName() {
        return "openai";
    }

    @Override
    public ChatResponse chat(ChatRequest request) {
        String url = baseUrl + "/chat/completions";
        Map<String, Object> payload = preparePayload(request, false);

        try {
            String jsonPayload = MAPPER.writeValueAsString(payload);
            String responseBody = httpClient.post(url, getHeaders(), jsonPayload);
            return parseChatResponse(responseBody);
        } catch (HttpResponseException e) {
            handleHttpException(e);
            throw new ProviderException(providerName(), "OpenAI API call failed", e);
        } catch (Exception e) {
            throw new ProviderException(providerName(), "Failed to execute OpenAI chat request", e);
        }
    }

    @Override
    public Stream<ChatChunk> stream(ChatRequest request) {
        String url = baseUrl + "/chat/completions";
        Map<String, Object> payload = preparePayload(request, true);

        try {
            String jsonPayload = MAPPER.writeValueAsString(payload);
            Stream<SseEvent> sseStream = httpClient.postStream(url, getHeaders(), jsonPayload);

            return sseStream
                    .filter(event -> !event.isDone() && event.data() != null && !event.data().isBlank())
                    .map(this::parseChatChunk)
                    .filter(Objects::nonNull);
        } catch (HttpResponseException e) {
            handleHttpException(e);
            throw new ProviderException(providerName(), "OpenAI streaming request failed", e);
        } catch (Exception e) {
            throw new ProviderException(providerName(), "Failed to execute OpenAI stream request", e);
        }
    }

    private Map<String, String> getHeaders() {
        return Map.of("Authorization", "Bearer " + apiKey);
    }

    private Map<String, Object> preparePayload(ChatRequest request, boolean stream) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", request.model() != null ? request.model() : this.model);
        payload.put("stream", stream);

        if (request.temperature() != null) payload.put("temperature", request.temperature());
        if (request.topP() != null) payload.put("top_p", request.topP());
        if (request.maxTokens() != null) payload.put("max_tokens", request.maxTokens());

        List<Map<String, Object>> messagesPayload = new ArrayList<>();
        for (ChatMessage msg : request.messages()) {
            Map<String, Object> msgMap = new LinkedHashMap<>();
            msgMap.put("role", msg.role().getValue());

            if (msg instanceof ToolResponseMessage trm) {
                msgMap.put("role", "tool");
                msgMap.put("tool_call_id", trm.toolCallId());
                msgMap.put("content", trm.content());
            } else if (msg instanceof AssistantMessage am && am.hasToolCalls()) {
                msgMap.put("content", am.content());
                List<Map<String, Object>> toolCallsPayload = new ArrayList<>();
                for (ToolCall tc : am.toolCalls()) {
                    toolCallsPayload.add(Map.of(
                            "id", tc.id(),
                            "type", "function",
                            "function", Map.of(
                                    "name", tc.name(),
                                    "arguments", tc.argumentsJson()
                            )
                    ));
                }
                msgMap.put("tool_calls", toolCallsPayload);
            } else {
                msgMap.put("content", msg.content());
            }
            messagesPayload.add(msgMap);
        }
        payload.put("messages", messagesPayload);

        if (!request.tools().isEmpty()) {
            List<Map<String, Object>> toolsPayload = new ArrayList<>();
            for (Object toolObj : request.tools()) {
                if (toolObj instanceof Tool tool) {
                    ToolSpecification spec = tool.specification();
                    toolsPayload.add(Map.of(
                            "type", "function",
                            "function", Map.of(
                                    "name", spec.name(),
                                    "description", spec.description(),
                                    "parameters", spec.parametersJsonSchema()
                            )
                    ));
                }
            }
            if (!toolsPayload.isEmpty()) {
                payload.put("tools", toolsPayload);
            }
        }

        return payload;
    }

    private ChatResponse parseChatResponse(String body) throws Exception {
        Map<String, Object> root = MAPPER.readValue(body, new TypeReference<>() {});
        String id = (String) root.get("id");
        String respModel = (String) root.get("model");

        List<Map<String, Object>> choices = (List<Map<String, Object>>) root.get("choices");
        if (choices == null || choices.isEmpty()) {
            return new ChatResponse(id, respModel, AssistantMessage.of(""), FinishReason.STOP, Usage.empty());
        }

        Map<String, Object> choice0 = choices.get(0);
        String finishStr = (String) choice0.get("finish_reason");
        FinishReason finishReason = parseFinishReason(finishStr);

        Map<String, Object> messageObj = (Map<String, Object>) choice0.get("message");
        String content = messageObj != null ? (String) messageObj.get("content") : "";

        List<ToolCall> toolCalls = new ArrayList<>();
        if (messageObj != null && messageObj.containsKey("tool_calls")) {
            List<Map<String, Object>> rawToolCalls = (List<Map<String, Object>>) messageObj.get("tool_calls");
            if (rawToolCalls != null) {
                for (Map<String, Object> tcMap : rawToolCalls) {
                    String tcId = (String) tcMap.get("id");
                    Map<String, Object> fnMap = (Map<String, Object>) tcMap.get("function");
                    String fnName = fnMap != null ? (String) fnMap.get("name") : "";
                    String fnArgs = fnMap != null ? (String) fnMap.get("arguments") : "{}";
                    toolCalls.add(new ToolCall(tcId, fnName, fnArgs));
                }
            }
        }

        Usage usage = Usage.empty();
        if (root.containsKey("usage")) {
            Map<String, Object> uMap = (Map<String, Object>) root.get("usage");
            if (uMap != null) {
                int pt = uMap.containsKey("prompt_tokens") ? ((Number) uMap.get("prompt_tokens")).intValue() : 0;
                int ct = uMap.containsKey("completion_tokens") ? ((Number) uMap.get("completion_tokens")).intValue() : 0;
                int tt = uMap.containsKey("total_tokens") ? ((Number) uMap.get("total_tokens")).intValue() : pt + ct;
                usage = new Usage(pt, ct, tt);
            }
        }

        return new ChatResponse(id, respModel, AssistantMessage.of(content, toolCalls), finishReason, usage);
    }

    private ChatChunk parseChatChunk(SseEvent event) {
        try {
            Map<String, Object> root = MAPPER.readValue(event.data(), new TypeReference<>() {});
            String id = (String) root.get("id");
            List<Map<String, Object>> choices = (List<Map<String, Object>>) root.get("choices");
            if (choices == null || choices.isEmpty()) return null;

            Map<String, Object> choice0 = choices.get(0);
            Map<String, Object> delta = (Map<String, Object>) choice0.get("delta");
            String deltaContent = delta != null ? (String) delta.get("content") : null;

            String finishStr = (String) choice0.get("finish_reason");
            FinishReason finishReason = finishStr != null ? parseFinishReason(finishStr) : null;

            List<ToolCallDelta> toolCallDeltas = new ArrayList<>();
            if (delta != null && delta.containsKey("tool_calls")) {
                List<Map<String, Object>> rawDeltas = (List<Map<String, Object>>) delta.get("tool_calls");
                if (rawDeltas != null) {
                    for (Map<String, Object> tcMap : rawDeltas) {
                        int index = tcMap.containsKey("index") ? ((Number) tcMap.get("index")).intValue() : 0;
                        String tcId = (String) tcMap.get("id");
                        Map<String, Object> fnMap = (Map<String, Object>) tcMap.get("function");
                        String fnName = fnMap != null ? (String) fnMap.get("name") : null;
                        String fnArgs = fnMap != null ? (String) fnMap.get("arguments") : null;
                        toolCallDeltas.add(new ToolCallDelta(index, tcId, fnName, fnArgs));
                    }
                }
            }

            return new ChatChunk(id, deltaContent, toolCallDeltas, finishReason, null);
        } catch (Exception e) {
            log.trace("Error parsing chunk: {}", event.data(), e);
            return null;
        }
    }

    private FinishReason parseFinishReason(String finishStr) {
        if (finishStr == null) return FinishReason.STOP;
        return switch (finishStr.toLowerCase()) {
            case "tool_calls" -> FinishReason.TOOL_CALLS;
            case "length" -> FinishReason.LENGTH;
            case "content_filter" -> FinishReason.CONTENT_FILTER;
            default -> FinishReason.STOP;
        };
    }

    private void handleHttpException(HttpResponseException e) {
        if (e.getStatusCode() == 401 || e.getStatusCode() == 403) {
            throw new AuthenticationException("OpenAI authentication failed: " + e.getBody(), e);
        }
        if (e.getStatusCode() == 429) {
            throw new RateLimitException("OpenAI rate limit exceeded: " + e.getBody(), e);
        }
    }

    public static class Builder {
        private final String apiKey;
        private String model = "gpt-4o";
        private String baseUrl = "https://api.openai.com/v1";
        private Duration timeout = Duration.ofSeconds(60);

        public Builder(String apiKey) {
            this.apiKey = apiKey;
        }

        public Builder model(String model) {
            this.model = model;
            return this;
        }

        public Builder baseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
            return this;
        }

        public Builder timeout(Duration timeout) {
            this.timeout = timeout;
            return this;
        }

        public OpenAIProvider build() {
            return new OpenAIProvider(apiKey, model, baseUrl, timeout);
        }
    }
}
