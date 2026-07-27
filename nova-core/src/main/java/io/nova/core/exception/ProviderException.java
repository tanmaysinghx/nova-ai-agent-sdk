package io.nova.core.exception;

public class ProviderException extends NovaException {
    private final String providerName;

    public ProviderException(String providerName, String message) {
        super("[" + providerName + "] " + message);
        this.providerName = providerName;
    }

    public ProviderException(String providerName, String message, Throwable cause) {
        super("[" + providerName + "] " + message, cause);
        this.providerName = providerName;
    }

    public String getProviderName() {
        return providerName;
    }
}
