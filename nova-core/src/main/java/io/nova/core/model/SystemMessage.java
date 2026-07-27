package io.nova.core.model;

/**
 * System prompt instructing the LLM model on behavior.
 */
public record SystemMessage(String content) implements ChatMessage {

    @Override
    public Role role() {
        return Role.SYSTEM;
    }

    public static SystemMessage of(String content) {
        return new SystemMessage(content);
    }
}
