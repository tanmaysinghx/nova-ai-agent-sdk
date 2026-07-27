package io.nova.anthropic;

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
 * Anthropic Claude LLM Provider implementation supporting Messages API and SSE streaming.
 */
public class AnthropicProvider implements LlmProvider {

    private static final Logger log = LoggerFactory.getLogger(AnthropicProvider.class);
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private final String apiKey;
    private final String model;
    private final String baseUrl;
    private final NovaHttpClient httpClient;

    public AnthropicProvider(String apiKey, String model, String baseUrl, Duration timeout) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new AuthenticationException("Anthropic API key must be provided");
        }
        this.apiKey = apiKey;
        this.model = model != null && !model.isBlank() ? model : "claude-3-5-sonnet-20241022";
        this.baseUrl = baseUrl != null && !baseUrl.isBlank() ? baseUrl : "https://api.anthropic.com/v1";
        this.httpClient = NovaHttpClient.create(timeout);
    }

    public static Builder builder(String apiKey) {
        return new Builder(apiKey);
    }

    @Override
    public String providerName() {
        return "anthropic";
    }

    @Override
    public ChatResponse chat(ChatRequest request) {
        String url = baseUrl + "/messages";
        Map<String, Object> payload = preparePayload(request, false);

        try {
            String jsonPayload = MAPPER.writeValueAsString(payload);
            String responseBody = httpClient.post(url, getHeaders(), jsonPayload);
            return parseAnthropicResponse(responseBody);
        } catch (HttpResponseException e) {
            handleHttpException(e);
            throw new ProviderException(providerName(), "Anthropic request failed", e);
        } catch (Exception e) {
            throw new ProviderException(providerName(), "Failed to execute Anthropic chat request", e);
        }
    }

    @Override
    public Stream<ChatChunk> stream(ChatRequest request) {
        String url = baseUrl + "/messages";
        Map<String, Object> payload = preparePayload(request, true);

        try {
            String jsonPayload = MAPPER.writeValueAsString(payload);
            Stream<SseEvent> sseStream = httpClient.postStream(url, getHeaders(), jsonPayload);

            return sseStream
                    .filter(event -> event.data() != null && !event.data().isBlank())
                    .map(this::parseAnthropicChunk)
                    .filter(Objects::nonNull);
        } catch (HttpResponseException e) {
            handleHttpException(e);
            throw new ProviderException(providerName(), "Anthropic streaming request failed", e);
        } catch (Exception e) {
            throw new ProviderException(providerName(), "Failed to execute Anthropic stream request", e);
        }
    }

    private Map<String, String> getHeaders() {
        return Map.of(
                "x-api-key", apiKey,
                "anthropic-version", "2023-06-01"
        );
    }

    private Map<String, Object> preparePayload(ChatRequest request, boolean stream) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", request.model() != null ? request.model() : this.model);
        payload.put("max_tokens", request.maxTokens() != null ? request.maxTokens() : 1024);
        payload.put("stream", stream);

        StringBuilder systemSb = new StringBuilder();
        List<Map<String, Object>> messagesPayload = new ArrayList<>();

        for (ChatMessage msg : request.messages()) {
            if (msg instanceof SystemMessage sm) {
                if (systemSb.length() > 0) systemSb.append("\n");
                systemSb.append(sm.content());
                continue;
            }

            Map<String, Object> msgMap = new LinkedHashMap<>();
            msgMap.put("role", msg.role() == Role.ASSISTANT ? "assistant" : "user");
            msgMap.put("content", msg.content());
            messagesPayload.add(msgMap);
        }

        if (systemSb.length() > 0) {
            payload.put("system", systemSb.toString());
        }
        payload.put("messages", messagesPayload);

        if (!request.tools().isEmpty()) {
            List<Map<String, Object>> toolsPayload = new ArrayList<>();
            for (Object toolObj : request.tools()) {
                if (toolObj instanceof Tool tool) {
                    ToolSpecification spec = tool.specification();
                    toolsPayload.add(Map.of(
                            "name", spec.name(),
                            "description", spec.description(),
                            "input_schema", spec.parametersJsonSchema()
                    ));
                }
            }
            if (!toolsPayload.isEmpty()) {
                payload.put("tools", toolsPayload);
            }
        }

        return payload;
    }

    private ChatResponse parseAnthropicResponse(String body) throws Exception {
        Map<String, Object> root = MAPPER.readValue(body, new TypeReference<>() {});
        String id = (String) root.get("id");
        String respModel = (String) root.get("model");

        List<Map<String, Object>> contentBlocks = (List<Map<String, Object>>) root.get("content");
        StringBuilder textSb = new StringBuilder();
        List<ToolCall> toolCalls = new ArrayList<>();

        if (contentBlocks != null) {
            for (Map<String, Object> block : contentBlocks) {
                String type = (String) block.get("type");
                if ("text".equals(type)) {
                    textSb.append(block.get("text"));
                } else if ("tool_use".equals(type)) {
                    String tcId = (String) block.get("id");
                    String fnName = (String) block.get("name");
                    Object inputObj = block.get("input");
                    String fnArgs = inputObj != null ? MAPPER.writeValueAsString(inputObj) : "{}";
                    toolCalls.add(new ToolCall(tcId, fnName, fnArgs));
                }
            }
        }

        Usage usage = Usage.empty();
        if (root.containsKey("usage")) {
            Map<String, Object> uMap = (Map<String, Object>) root.get("usage");
            if (uMap != null) {
                int inputTokens = uMap.containsKey("input_tokens") ? ((Number) uMap.get("input_tokens")).intValue() : 0;
                int outputTokens = uMap.containsKey("output_tokens") ? ((Number) uMap.get("output_tokens")).intValue() : 0;
                usage = new Usage(inputTokens, outputTokens, inputTokens + outputTokens);
            }
        }

        FinishReason finishReason = toolCalls.isEmpty() ? FinishReason.STOP : FinishReason.TOOL_CALLS;
        return new ChatResponse(id, respModel, AssistantMessage.of(textSb.toString(), toolCalls), finishReason, usage);
    }

    private ChatChunk parseAnthropicChunk(SseEvent event) {
        try {
            Map<String, Object> root = MAPPER.readValue(event.data(), new TypeReference<>() {});
            String type = (String) root.get("type");
            if ("content_block_delta".equals(type)) {
                Map<String, Object> delta = (Map<String, Object>) root.get("delta");
                if (delta != null && "text_delta".equals(delta.get("type"))) {
                    String text = (String) delta.get("text");
                    return ChatChunk.text(text);
                }
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    private void handleHttpException(HttpResponseException e) {
        if (e.getStatusCode() == 401 || e.getStatusCode() == 403) {
            throw new AuthenticationException("Anthropic authentication failed: " + e.getBody(), e);
        }
        if (e.getStatusCode() == 429) {
            throw new RateLimitException("Anthropic rate limit exceeded: " + e.getBody(), e);
        }
    }

    public static class Builder {
        private final String apiKey;
        private String model = "claude-3-5-sonnet-20241022";
        private String baseUrl = "https://api.anthropic.com/v1";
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

        public AnthropicProvider build() {
            return new AnthropicProvider(apiKey, model, baseUrl, timeout);
        }
    }
}
