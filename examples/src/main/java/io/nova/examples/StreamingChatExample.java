package io.nova.examples;

import io.nova.core.agent.Nova;
import io.nova.core.agent.NovaAgent;
import io.nova.core.model.AssistantMessage;
import io.nova.core.model.ChatChunk;
import io.nova.core.model.ChatRequest;
import io.nova.core.model.ChatResponse;
import io.nova.core.provider.LlmProvider;

import java.util.stream.Stream;

public class StreamingChatExample {

    static class MockStreamingProvider implements LlmProvider {
        @Override
        public ChatResponse chat(ChatRequest request) {
            return new ChatResponse("1", "mock", AssistantMessage.of("Complete text"), null, null);
        }

        @Override
        public Stream<ChatChunk> stream(ChatRequest request) {
            return Stream.of(
                    ChatChunk.text("Once "),
                    ChatChunk.text("upon "),
                    ChatChunk.text("a "),
                    ChatChunk.text("time "),
                    ChatChunk.text("in "),
                    ChatChunk.text("Java "),
                    ChatChunk.text("25...\n")
            );
        }

        @Override
        public String providerName() {
            return "mock-streaming";
        }
    }

    public static void main(String[] args) {
        System.out.println("=== Nova AI Agent SDK: Streaming Chat Example ===");

        NovaAgent agent = Nova.builder()
                .provider(new MockStreamingProvider())
                .build();

        agent.stream("Write a story")
                .onToken(token -> System.out.print(token))
                .onComplete(() -> System.out.println("Done!"))
                .blockingGet();
    }
}
