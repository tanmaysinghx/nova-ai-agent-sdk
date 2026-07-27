package io.nova.http;

/**
 * Represents a Server-Sent Event (SSE).
 *
 * @param event the event type (e.g. "message")
 * @param data  the event payload string
 * @param id    the optional event ID
 */
public record SseEvent(String event, String data, String id) {

    public static final String DONE_TOKEN = "[DONE]";

    public boolean isDone() {
        return DONE_TOKEN.equalsIgnoreCase(data != null ? data.trim() : "");
    }
}
