package io.nova.core.model;

import java.util.List;

/**
 * Represents a streaming chunk emitted by an LlmProvider.
 */
public record ChatChunk(
        String id,
        String deltaContent,
        List<ToolCallDelta> toolCallDeltas,
        FinishReason finishReason,
        Usage usage
) {
    public ChatChunk {
        toolCallDeltas = toolCallDeltas != null ? List.copyOf(toolCallDeltas) : List.of();
    }

    public static ChatChunk text(String deltaContent) {
        return new ChatChunk(null, deltaContent, List.of(), null, null);
    }
}
