package io.nova.core.exception;

/**
 * Base exception for all Nova AI Agent SDK errors.
 */
public class NovaException extends RuntimeException {

    public NovaException(String message) {
        super(message);
    }

    public NovaException(String message, Throwable cause) {
        super(message, cause);
    }
}
