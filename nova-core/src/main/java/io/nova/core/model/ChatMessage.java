package io.nova.core.model;

/**
 * Sealed interface representing any message in the chat conversation.
 */
public sealed interface ChatMessage permits UserMessage, AssistantMessage, SystemMessage, ToolResponseMessage {
    Role role();
    String content();
}
