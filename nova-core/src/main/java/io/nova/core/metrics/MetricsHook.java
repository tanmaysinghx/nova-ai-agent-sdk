package io.nova.core.metrics;

import io.nova.core.model.ChatRequest;
import io.nova.core.model.ChatResponse;

/**
 * Observer hook for recording metrics and tracing agent events.
 */
public interface MetricsHook {

    default void onRequestStart(ChatRequest request) {}

    default void onTokenReceived(String token) {}

    default void onRequestSuccess(ChatRequest request, ChatResponse response, long durationMs) {}

    default void onRequestError(ChatRequest request, Throwable throwable, long durationMs) {}

    default void onToolExecuted(String toolName, boolean success, long durationMs) {}
}
