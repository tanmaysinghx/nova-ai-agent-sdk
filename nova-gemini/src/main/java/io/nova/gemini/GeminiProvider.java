package io.nova.gemini;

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
 * Google Gemini LLM Provider implementation supporting generateContent and SSE streaming.
 */
public class GeminiProvider implements LlmProvider {

    private static final Logger log = LoggerFactory.getLogger(GeminiProvider.class);
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private final String apiKey;
    private final String model;
    private final String baseUrl;
    private final NovaHttpClient httpClient;

    public GeminiProvider(String apiKey, String model, String baseUrl, Duration timeout) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new AuthenticationException("Gemini API key must be provided");
        }
        this.apiKey = apiKey;
        this.model = model != null && !model.isBlank() ? model : "gemini-1.5-flash";
        this.baseUrl = baseUrl != null && !baseUrl.isBlank() ? baseUrl : "https://generativelanguage.googleapis.com/v1beta";
        this.httpClient = NovaHttpClient.create(timeout);
    }

    public static Builder builder(String apiKey) {
        return new Builder(apiKey);
    }

    @Override
    public String providerName() {
        return "gemini";
    }

    @Override
    public ChatResponse chat(ChatRequest request) {
        String targetModel = request.model() != null ? request.model() : this.model;
        String url = baseUrl + "/models/" + targetModel + ":generateContent?key=" + apiKey;

        Map<String, Object> payload = preparePayload(request);

        try {
            String jsonPayload = MAPPER.writeValueAsString(payload);
            String responseBody = httpClient.post(url, Map.of(), jsonPayload);
            return parseGeminiResponse(responseBody, targetModel);
        } catch (HttpResponseException e) {
            handleHttpException(e);
            throw new ProviderException(providerName(), "Gemini API request failed", e);
        } catch (Exception e) {
            throw new ProviderException(providerName(), "Failed to execute Gemini chat request", e);
        }
    }

    @Override
    public Stream<ChatChunk> stream(ChatRequest request) {
        String targetModel = request.model() != null ? request.model() : this.model;
        String url = baseUrl + "/models/" + targetModel + ":streamGenerateContent?alt=sse&key=" + apiKey;

        Map<String, Object> payload = preparePayload(request);

        try {
            String jsonPayload = MAPPER.writeValueAsString(payload);
            Stream<SseEvent> sseStream = httpClient.postStream(url, Map.of(), jsonPayload);

            return sseStream
                    .filter(event -> !event.isDone() && event.data() != null && !event.data().isBlank())
                    .map(event -> parseGeminiChunk(event, targetModel))
                    .filter(Objects::nonNull);
        } catch (HttpResponseException e) {
            handleHttpException(e);
            throw new ProviderException(providerName(), "Gemini streaming request failed", e);
        } catch (Exception e) {
            throw new ProviderException(providerName(), "Failed to execute Gemini stream request", e);
        }
    }

    private Map<String, Object> preparePayload(ChatRequest request) {
        Map<String, Object> payload = new LinkedHashMap<>();
        List<Map<String, Object>> contents = new ArrayList<>();

        for (ChatMessage msg : request.messages()) {
            if (msg instanceof SystemMessage sm) {
                payload.put("systemInstruction", Map.of("parts", List.of(Map.of("text", sm.content()))));
                continue;
            }

            Map<String, Object> contentMap = new LinkedHashMap<>();
            String geminiRole = (msg.role() == Role.ASSISTANT) ? "model" : "user";
            contentMap.put("role", geminiRole);

            List<Map<String, Object>> parts = new ArrayList<>();
            if (msg instanceof ToolResponseMessage trm) {
                parts.add(Map.of("functionResponse", Map.of(
                        "name", trm.toolName(),
                        "response", Map.of("name", trm.toolName(), "content", trm.content())
                )));
            } else if (msg instanceof AssistantMessage am && am.hasToolCalls()) {
                if (am.content() != null && !am.content().isBlank()) {
                    parts.add(Map.of("text", am.content()));
                }
                for (ToolCall tc : am.toolCalls()) {
                    parts.add(Map.of("functionCall", Map.of(
                            "name", tc.name(),
                            "args", parseJsonMap(tc.argumentsJson())
                    )));
                }
            } else {
                parts.add(Map.of("text", msg.content()));
            }
            contentMap.put("parts", parts);
            contents.add(contentMap);
        }
        payload.put("contents", contents);

        if (!request.tools().isEmpty()) {
            List<Map<String, Object>> funcDecls = new ArrayList<>();
            for (Object toolObj : request.tools()) {
                if (toolObj instanceof Tool tool) {
                    ToolSpecification spec = tool.specification();
                    funcDecls.add(Map.of(
                            "name", spec.name(),
                            "description", spec.description(),
                            "parameters", spec.parametersJsonSchema()
                    ));
                }
            }
            if (!funcDecls.isEmpty()) {
                payload.put("tools", List.of(Map.of("functionDeclarations", funcDecls)));
            }
        }

        return payload;
    }

    private ChatResponse parseGeminiResponse(String body, String model) throws Exception {
        Map<String, Object> root = MAPPER.readValue(body, new TypeReference<>() {});
        List<Map<String, Object>> candidates = (List<Map<String, Object>>) root.get("candidates");
        if (candidates == null || candidates.isEmpty()) {
            return new ChatResponse("gemini-" + System.currentTimeMillis(), model, AssistantMessage.of(""), FinishReason.STOP, Usage.empty());
        }

        Map<String, Object> cand0 = candidates.get(0);
        Map<String, Object> contentObj = (Map<String, Object>) cand0.get("content");
        List<Map<String, Object>> parts = contentObj != null ? (List<Map<String, Object>>) contentObj.get("parts") : List.of();

        StringBuilder textSb = new StringBuilder();
        List<ToolCall> toolCalls = new ArrayList<>();

        if (parts != null) {
            for (Map<String, Object> part : parts) {
                if (part.containsKey("text")) {
                    textSb.append(part.get("text"));
                }
                if (part.containsKey("functionCall")) {
                    Map<String, Object> fc = (Map<String, Object>) part.get("functionCall");
                    String fnName = (String) fc.get("name");
                    Object argsObj = fc.get("args");
                    String fnArgs = argsObj != null ? MAPPER.writeValueAsString(argsObj) : "{}";
                    toolCalls.add(new ToolCall("call_" + UUID.randomUUID(), fnName, fnArgs));
                }
            }
        }

        FinishReason finishReason = FinishReason.STOP;
        if (!toolCalls.isEmpty()) {
            finishReason = FinishReason.TOOL_CALLS;
        }

        return new ChatResponse(
                "gemini-" + System.currentTimeMillis(),
                model,
                AssistantMessage.of(textSb.toString(), toolCalls),
                finishReason,
                Usage.empty()
        );
    }

    private ChatChunk parseGeminiChunk(SseEvent event, String model) {
        try {
            Map<String, Object> root = MAPPER.readValue(event.data(), new TypeReference<>() {});
            List<Map<String, Object>> candidates = (List<Map<String, Object>>) root.get("candidates");
            if (candidates == null || candidates.isEmpty()) return null;

            Map<String, Object> cand0 = candidates.get(0);
            Map<String, Object> contentObj = (Map<String, Object>) cand0.get("content");
            List<Map<String, Object>> parts = contentObj != null ? (List<Map<String, Object>>) contentObj.get("parts") : List.of();

            StringBuilder textSb = new StringBuilder();
            if (parts != null) {
                for (Map<String, Object> part : parts) {
                    if (part.containsKey("text")) {
                        textSb.append(part.get("text"));
                    }
                }
            }

            return ChatChunk.text(textSb.toString());
        } catch (Exception e) {
            return null;
        }
    }

    private Map<String, Object> parseJsonMap(String json) {
        try {
            return MAPPER.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Map.of();
        }
    }

    private void handleHttpException(HttpResponseException e) {
        if (e.getStatusCode() == 401 || e.getStatusCode() == 403) {
            throw new AuthenticationException("Gemini authentication failed: " + e.getBody(), e);
        }
        if (e.getStatusCode() == 429) {
            throw new RateLimitException("Gemini rate limit exceeded: " + e.getBody(), e);
        }
    }

    public static class Builder {
        private final String apiKey;
        private String model = "gemini-1.5-flash";
        private String baseUrl = "https://generativelanguage.googleapis.com/v1beta";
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

        public GeminiProvider build() {
            return new GeminiProvider(apiKey, model, baseUrl, timeout);
        }
    }
}
