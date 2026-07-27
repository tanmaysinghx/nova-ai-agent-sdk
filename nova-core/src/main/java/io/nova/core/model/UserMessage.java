package io.nova.core.model;

/**
 * Message sent by the end-user.
 */
public record UserMessage(String content) implements ChatMessage {
    @Override
    public Role role() {
        return Role.USER;
    }

    public static UserMessage of(String content) {
        return new UserMessage(content);
    }
}
