package io.nova.core.model;

import java.util.List;

/**
 * Represents a completed response from an LlmProvider.
 */
public record ChatResponse(
        String id,
        String model,
        AssistantMessage message,
        FinishReason finishReason,
        Usage usage
) {
    public ChatResponse {
        if (usage == null) {
            usage = Usage.empty();
        }
    }

    public String content() {
        return message != null ? message.content() : "";
    }

    public boolean hasToolCalls() {
        return message != null && message.hasToolCalls();
    }

    public List<ToolCall> toolCalls() {
        return message != null ? message.toolCalls() : List.of();
    }
}
