package io.nova.core.model;

/**
 * Token usage stats for an LLM response.
 */
public record Usage(int promptTokens, int completionTokens, int totalTokens) {

    public static Usage empty() {
        return new Usage(0, 0, 0);
    }
}
