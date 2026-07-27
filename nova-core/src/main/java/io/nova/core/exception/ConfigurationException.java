package io.nova.core.exception;

public class ConfigurationException extends NovaException {
    public ConfigurationException(String message) {
        super(message);
    }

    public ConfigurationException(String message, Throwable cause) {
        super(message, cause);
    }
}
