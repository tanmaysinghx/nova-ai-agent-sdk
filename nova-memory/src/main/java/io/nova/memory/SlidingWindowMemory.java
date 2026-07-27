package io.nova.memory;

import io.nova.core.memory.Memory;
import io.nova.core.model.ChatMessage;
import io.nova.core.model.Role;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Sliding Window Memory retaining only the last N messages while preserving System prompts.
 */
public class SlidingWindowMemory implements Memory {

    private final int maxMessages;
    private final List<ChatMessage> messages = Collections.synchronizedList(new ArrayList<>());

    public SlidingWindowMemory(int maxMessages) {
        if (maxMessages <= 0) {
            throw new IllegalArgumentException("maxMessages must be greater than 0");
        }
        this.maxMessages = maxMessages;
    }

    public static SlidingWindowMemory of(int maxMessages) {
        return new SlidingWindowMemory(maxMessages);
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
            if (messages.size() <= maxMessages) {
                return List.copyOf(messages);
            }

            List<ChatMessage> result = new ArrayList<>();
            // Retain system messages from the beginning
            for (ChatMessage msg : messages) {
                if (msg.role() == Role.SYSTEM) {
                    result.add(msg);
                } else {
                    break; // stop at first non-system message
                }
            }

            int remainingCapacity = maxMessages - result.size();
            if (remainingCapacity > 0) {
                int startIndex = Math.max(result.size(), messages.size() - remainingCapacity);
                for (int i = startIndex; i < messages.size(); i++) {
                    result.add(messages.get(i));
                }
            }

            return List.copyOf(result);
        }
    }

    @Override
    public void clear() {
        messages.clear();
    }
}
