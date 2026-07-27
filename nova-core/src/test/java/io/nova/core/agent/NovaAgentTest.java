package io.nova.core.agent;

import io.nova.core.model.*;
import io.nova.core.provider.LlmProvider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NovaAgentTest {

    static class TestLlmProvider implements LlmProvider {
        @Override
        public ChatResponse chat(ChatRequest request) {
            return new ChatResponse(
                    "id-1",
                    "test-model",
                    AssistantMessage.of("Hello from Nova AI!"),
                    FinishReason.STOP,
                    Usage.empty()
            );
        }

        @Override
        public Stream<ChatChunk> stream(ChatRequest request) {
            return Stream.of(ChatChunk.text("Hello"), ChatChunk.text(" world"));
        }

        @Override
        public String providerName() {
            return "test-provider";
        }
    }

    @Test
    @DisplayName("Should execute basic chat conversation through provider")
    void testBasicChat() {
        LlmProvider provider = new TestLlmProvider();

        NovaAgent agent = Nova.builder()
                .provider(provider)
                .build();

        String answer = agent.chat("Hi agent");
        assertEquals("Hello from Nova AI!", answer);
    }
}
