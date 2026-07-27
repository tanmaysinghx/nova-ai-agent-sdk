package io.nova.memory;

import io.nova.core.memory.Memory;
import io.nova.core.model.ChatMessage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Thread-safe, unbounded in-memory conversation memory.
 */
public class InMemoryMemory implements Memory {

    private final List<ChatMessage> messages = Collections.synchronizedList(new ArrayList<>());

    public static InMemoryMemory create() {
        return new InMemoryMemory();
    }

    @Override
    public void add(ChatMessage message) {
        if (message != null) {
            messages.add(message);
        }
    }

    @Override
    public List<ChatMessage> getMessages() {
        synchronized (messages) {
            return List.copyOf(messages);
        }
    }

    @Override
    public void clear() {
        messages.clear();
    }
}
