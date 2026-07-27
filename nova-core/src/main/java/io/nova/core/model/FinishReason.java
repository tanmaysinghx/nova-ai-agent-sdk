package io.nova.core.model;

/**
 * Indicates why an LLM response completed.
 */
public enum FinishReason {
    STOP,
    LENGTH,
    TOOL_CALLS,
    CONTENT_FILTER,
    ERROR
}
