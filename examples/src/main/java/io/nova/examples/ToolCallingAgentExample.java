package io.nova.examples;

import io.nova.core.agent.Nova;
import io.nova.core.agent.NovaAgent;
import io.nova.core.model.*;
import io.nova.core.provider.LlmProvider;
import io.nova.tools.builtin.CalculatorTool;
import io.nova.tools.builtin.WeatherTool;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

public class ToolCallingAgentExample {

    static class MockToolCallingProvider implements LlmProvider {
        private final AtomicInteger step = new AtomicInteger(0);

        @Override
        public ChatResponse chat(ChatRequest request) {
            if (step.getAndIncrement() == 0) {
                // Return tool call for calculator
                return new ChatResponse(
                        "call_1",
                        "mock",
                        AssistantMessage.of("", List.of(new ToolCall("call_1", "calculator", "{\"operation\":\"add\",\"a\":15,\"b\":27}"))),
                        FinishReason.TOOL_CALLS,
                        null
                );
            } else {
                // Return final answer
                return new ChatResponse(
                        "call_2",
                        "mock",
                        AssistantMessage.of("The sum of 15 and 27 is 42.0."),
                        FinishReason.STOP,
                        null
                );
            }
        }

        @Override
        public Stream<ChatChunk> stream(ChatRequest request) {
            return Stream.of();
        }

        @Override
        public String providerName() {
            return "mock-tool-provider";
        }
    }

    public static void main(String[] args) {
        System.out.println("=== Nova AI Agent SDK: Automated Tool Calling Example ===");

        NovaAgent agent = Nova.builder()
                .provider(new MockToolCallingProvider())
                .tool(new CalculatorTool())
                .tool(new WeatherTool())
                .build();

        String answer = agent.chat("What is 15 plus 27?");
        System.out.println("Agent Answer: " + answer);
    }
}
