package io.nova.core.provider;

import io.nova.core.model.ChatChunk;
import io.nova.core.model.ChatRequest;
import io.nova.core.model.ChatResponse;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

/**
 * Common abstraction for all LLM providers.
 */
public interface LlmProvider {

    /**
     * Executes a synchronous chat request.
     *
     * @param request the chat request details
     * @return response from the LLM provider
     */
    ChatResponse chat(ChatRequest request);

    /**
     * Executes a streaming chat request.
     *
     * @param request the chat request details
     * @return stream of response chunks
     */
    Stream<ChatChunk> stream(ChatRequest request);

    /**
     * Asynchronously executes a chat request using Virtual Threads.
     *
     * @param request the chat request details
     * @return CompletableFuture holding the response
     */
    default CompletableFuture<ChatResponse> chatAsync(ChatRequest request) {
        return CompletableFuture.supplyAsync(() -> chat(request), Executors.newVirtualThreadPerTaskExecutor());
    }

    /**
     * Returns the name of the LLM provider (e.g., "openai", "gemini", "ollama", "anthropic").
     *
     * @return provider name
     */
    String providerName();
}
