package io.nova.core.agent;

import io.nova.core.model.ChatRequest;
import io.nova.core.model.ChatResponse;

import java.util.concurrent.CompletableFuture;

/**
 * Primary interface for interacting with an AI Agent.
 */
public interface NovaAgent {

    /**
     * Send a simple prompt to the agent and receive a string response.
     *
     * @param prompt user prompt string
     * @return response text
     */
    String chat(String prompt);

    /**
     * Send a structured request to the agent and receive a complete response.
     *
     * @param request detailed chat request
     * @return complete ChatResponse
     */
    ChatResponse chat(ChatRequest request);

    /**
     * Stream responses for a user prompt string.
     *
     * @param prompt user prompt string
     * @return fluent StreamResponse handler
     */
    StreamResponse stream(String prompt);

    /**
     * Stream responses for a structured chat request.
     *
     * @param request detailed chat request
     * @return fluent StreamResponse handler
     */
    StreamResponse stream(ChatRequest request);

    /**
     * Asynchronously send a user prompt.
     *
     * @param prompt user prompt string
     * @return CompletableFuture holding the response text
     */
    CompletableFuture<String> chatAsync(String prompt);
}
