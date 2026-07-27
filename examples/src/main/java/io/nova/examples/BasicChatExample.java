package io.nova.examples;

import io.nova.core.agent.Nova;
import io.nova.core.agent.NovaAgent;
import io.nova.core.model.AssistantMessage;
import io.nova.core.model.ChatRequest;
import io.nova.core.model.ChatResponse;
import io.nova.core.model.FinishReason;
import io.nova.core.provider.LlmProvider;
import io.nova.memory.InMemoryMemory;

import java.util.stream.Stream;

public class BasicChatExample {

    static class MockLlmProvider implements LlmProvider {
        @Override
        public ChatResponse chat(ChatRequest request) {
            return new ChatResponse(
                    "resp-1",
                    "mock-model",
                    AssistantMessage.of("Paris is the capital of France and a great destination for a weekend trip!"),
                    FinishReason.STOP,
                    null
            );
        }

        @Override
        public Stream<io.nova.core.model.ChatChunk> stream(ChatRequest request) {
            return Stream.of(io.nova.core.model.ChatChunk.text("Paris is wonderful!"));
        }

        @Override
        public String providerName() {
            return "mock";
        }
    }

    public static void main(String[] args) {
        System.out.println("=== Nova AI Agent SDK: Basic Chat Example ===");

        NovaAgent agent = Nova.builder()
                .provider(new MockLlmProvider())
                .memory(InMemoryMemory.create())
                .systemPrompt("You are a helpful travel guide assistant.")
                .build();

        String response = agent.chat("Plan a weekend trip");
        System.out.println("Agent Response: " + response);
    }
}
