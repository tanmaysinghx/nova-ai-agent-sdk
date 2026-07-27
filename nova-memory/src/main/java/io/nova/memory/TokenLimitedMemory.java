package io.nova.memory;

import io.nova.core.memory.Memory;
import io.nova.core.model.ChatMessage;
import io.nova.core.model.Role;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Token-Limited Memory that trims oldest non-system messages to keep total tokens below a specified ceiling.
 */
public class TokenLimitedMemory implements Memory {

    private final int maxTokens;
    private final List<ChatMessage> messages = Collections.synchronizedList(new ArrayList<>());

    public TokenLimitedMemory(int maxTokens) {
        if (maxTokens <= 0) {
            throw new IllegalArgumentException("maxTokens must be greater than 0");
        }
        this.maxTokens = maxTokens;
    }

    public static TokenLimitedMemory of(int maxTokens) {
        return new TokenLimitedMemory(maxTokens);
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
            List<ChatMessage> systemMsgs = new ArrayList<>();
            List<ChatMessage> nonSystemMsgs = new ArrayList<>();

            for (ChatMessage msg : messages) {
                if (msg.role() == Role.SYSTEM) {
                    systemMsgs.add(msg);
                } else {
                    nonSystemMsgs.add(msg);
                }
            }

            int systemTokens = systemMsgs.stream().mapToInt(this::estimateTokens).sum();
            int remainingTokenBudget = maxTokens - systemTokens;

            List<ChatMessage> selectedNonSystem = new ArrayList<>();
            int accumulatedTokens = 0;

            // Iterate backwards from latest messages
            for (int i = nonSystemMsgs.size() - 1; i >= 0; i--) {
                ChatMessage msg = nonSystemMsgs.get(i);
                int msgTokens = estimateTokens(msg);
                if (accumulatedTokens + msgTokens <= remainingTokenBudget || selectedNonSystem.isEmpty()) {
                    selectedNonSystem.add(0, msg);
                    accumulatedTokens += msgTokens;
                } else {
                    break;
                }
            }

            List<ChatMessage> result = new ArrayList<>(systemMsgs);
            result.addAll(selectedNonSystem);
            return List.copyOf(result);
        }
    }

    @Override
    public void clear() {
        messages.clear();
    }

    private int estimateTokens(ChatMessage message) {
        if (message == null || message.content() == null) {
            return 0;
        }
        // Heuristic: ~4 characters per token
        return Math.max(1, message.content().length() / 4);
    }
}
