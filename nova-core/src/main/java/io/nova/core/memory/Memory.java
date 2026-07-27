package io.nova.core.memory;

import io.nova.core.model.ChatMessage;

import java.util.List;

/**
 * Common abstraction for conversation memory.
 */
public interface Memory {

    /**
     * Appends a message to memory.
     *
     * @param message chat message to store
     */
    void add(ChatMessage message);

    /**
     * Retrieves all stored messages in chronological order.
     *
     * @return list of chat messages
     */
    List<ChatMessage> getMessages();

    /**
     * Clears all stored messages.
     */
    void clear();
}
