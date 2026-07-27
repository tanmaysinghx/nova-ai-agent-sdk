package io.nova.core.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Chat request object submitted to an LlmProvider.
 */
public record ChatRequest(
        List<ChatMessage> messages,
        String model,
        Double temperature,
        Double topP,
        Integer maxTokens,
        List<String> stopSequences,
        List<Object> tools
) {
    public ChatRequest {
        messages = messages != null ? List.copyOf(messages) : List.of();
        stopSequences = stopSequences != null ? List.copyOf(stopSequences) : List.of();
        tools = tools != null ? List.copyOf(tools) : List.of();
    }

    public static Builder builder() {
        return new Builder();
    }

    public static ChatRequest user(String prompt) {
        return builder().message(UserMessage.of(prompt)).build();
    }

    public static class Builder {
        private final List<ChatMessage> messages = new ArrayList<>();
        private String model;
        private Double temperature;
        private Double topP;
        private Integer maxTokens;
        private final List<String> stopSequences = new ArrayList<>();
        private final List<Object> tools = new ArrayList<>();

        public Builder message(ChatMessage message) {
            if (message != null) {
                this.messages.add(message);
            }
            return this;
        }

        public Builder messages(List<ChatMessage> messages) {
            if (messages != null) {
                this.messages.addAll(messages);
            }
            return this;
        }

        public Builder model(String model) {
            this.model = model;
            return this;
        }

        public Builder temperature(Double temperature) {
            this.temperature = temperature;
            return this;
        }

        public Builder topP(Double topP) {
            this.topP = topP;
            return this;
        }

        public Builder maxTokens(Integer maxTokens) {
            this.maxTokens = maxTokens;
            return this;
        }

        public Builder stopSequence(String stop) {
            if (stop != null) {
                this.stopSequences.add(stop);
            }
            return this;
        }

        public Builder tool(Object tool) {
            if (tool != null) {
                this.tools.add(tool);
            }
            return this;
        }

        public Builder tools(List<?> tools) {
            if (tools != null) {
                this.tools.addAll(tools);
            }
            return this;
        }

        public ChatRequest build() {
            return new ChatRequest(messages, model, temperature, topP, maxTokens, stopSequences, tools);
        }
    }
}
