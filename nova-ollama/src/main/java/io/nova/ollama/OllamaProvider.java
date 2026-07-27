package io.nova.ollama;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.nova.core.exception.ProviderException;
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
 * Ollama LLM Provider implementation for local models (e.g. llama3, mistral, qwen).
 */
public class OllamaProvider implements LlmProvider {

    private static final Logger log = LoggerFactory.getLogger(OllamaProvider.class);
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private final String model;
    private final String baseUrl;
    private final NovaHttpClient httpClient;

    public OllamaProvider(String model, String baseUrl, Duration timeout) {
        this.model = model != null && !model.isBlank() ? model : "llama3";
        this.baseUrl = baseUrl != null && !baseUrl.isBlank() ? baseUrl : "http://localhost:11434";
        this.httpClient = NovaHttpClient.create(timeout);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public String providerName() {
        return "ollama";
    }

    @Override
    public ChatResponse chat(ChatRequest request) {
        String url = baseUrl + "/api/chat";
        Map<String, Object> payload = preparePayload(request, false);

        try {
            String jsonPayload = MAPPER.writeValueAsString(payload);
            String responseBody = httpClient.post(url, Map.of(), jsonPayload);
            return parseOllamaResponse(responseBody);
        } catch (HttpResponseException e) {
            throw new ProviderException(providerName(), "Ollama request failed with status " + e.getStatusCode() + ": " + e.getBody(), e);
        } catch (Exception e) {
            throw new ProviderException(providerName(), "Failed to execute Ollama chat request", e);
        }
    }

    @Override
    public Stream<ChatChunk> stream(ChatRequest request) {
        String url = baseUrl + "/api/chat";
        Map<String, Object> payload = preparePayload(request, true);

        try {
            String jsonPayload = MAPPER.writeValueAsString(payload);
            Stream<SseEvent> sseStream = httpClient.postStream(url, Map.of(), jsonPayload);

            return sseStream
                    .filter(event -> event.data() != null && !event.data().isBlank())
                    .map(this::parseOllamaChunk)
                    .filter(Objects::nonNull);
        } catch (HttpResponseException e) {
            throw new ProviderException(providerName(), "Ollama streaming request failed", e);
        } catch (Exception e) {
            throw new ProviderException(providerName(), "Failed to execute Ollama stream request", e);
        }
    }

    private Map<String, Object> preparePayload(ChatRequest request, boolean stream) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", request.model() != null ? request.model() : this.model);
        payload.put("stream", stream);

        List<Map<String, Object>> messagesPayload = new ArrayList<>();
        for (ChatMessage msg : request.messages()) {
            Map<String, Object> msgMap = new LinkedHashMap<>();
            msgMap.put("role", msg.role().getValue());
            msgMap.put("content", msg.content());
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

    private ChatResponse parseOllamaResponse(String body) throws Exception {
        Map<String, Object> root = MAPPER.readValue(body, new TypeReference<>() {});
        String respModel = (String) root.get("model");

        Map<String, Object> messageObj = (Map<String, Object>) root.get("message");
        String content = messageObj != null ? (String) messageObj.get("content") : "";

        List<ToolCall> toolCalls = new ArrayList<>();
        if (messageObj != null && messageObj.containsKey("tool_calls")) {
            List<Map<String, Object>> rawToolCalls = (List<Map<String, Object>>) messageObj.get("tool_calls");
            if (rawToolCalls != null) {
                for (Map<String, Object> tcMap : rawToolCalls) {
                    Map<String, Object> fnMap = (Map<String, Object>) tcMap.get("function");
                    String fnName = fnMap != null ? (String) fnMap.get("name") : "";
                    Object fnArgs = fnMap != null ? fnMap.get("arguments") : Map.of();
                    String fnArgsStr = fnArgs instanceof String s ? s : MAPPER.writeValueAsString(fnArgs);
                    toolCalls.add(new ToolCall("ollama_call_" + UUID.randomUUID(), fnName, fnArgsStr));
                }
            }
        }

        FinishReason finishReason = toolCalls.isEmpty() ? FinishReason.STOP : FinishReason.TOOL_CALLS;
        return new ChatResponse("ollama-" + System.currentTimeMillis(), respModel, AssistantMessage.of(content, toolCalls), finishReason, Usage.empty());
    }

    private ChatChunk parseOllamaChunk(SseEvent event) {
        try {
            Map<String, Object> root = MAPPER.readValue(event.data(), new TypeReference<>() {});
            Map<String, Object> messageObj = (Map<String, Object>) root.get("message");
            String delta = messageObj != null ? (String) messageObj.get("content") : "";
            Boolean done = (Boolean) root.get("done");
            FinishReason finishReason = Boolean.TRUE.equals(done) ? FinishReason.STOP : null;

            return new ChatChunk(null, delta, List.of(), finishReason, null);
        } catch (Exception e) {
            return null;
        }
    }

    public static class Builder {
        private String model = "llama3";
        private String baseUrl = "http://localhost:11434";
        private Duration timeout = Duration.ofSeconds(60);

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

        public OllamaProvider build() {
            return new OllamaProvider(model, baseUrl, timeout);
        }
    }
}
