package io.nova.http;

import java.util.Map;

/**
 * Exception thrown when an HTTP response indicates a non-2xx status code.
 */
public class HttpResponseException extends RuntimeException {

    private final int statusCode;
    private final String body;
    private final Map<String, String> headers;

    public HttpResponseException(int statusCode, String body, Map<String, String> headers) {
        super("HTTP request failed with status code " + statusCode + ": " + body);
        this.statusCode = statusCode;
        this.body = body;
        this.headers = headers != null ? Map.copyOf(headers) : Map.of();
    }

    public int getStatusCode() {
        return statusCode;
    }

    public String getBody() {
        return body;
    }

    public Map<String, String> getHeaders() {
        return headers;
    }
}
