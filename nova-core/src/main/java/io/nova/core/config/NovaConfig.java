package io.nova.core.config;

import java.time.Duration;
import java.util.Optional;

/**
 * Global Configuration API for Nova AI Agent SDK.
 * Reads configuration from Java System Properties or Environment Variables.
 */
public class NovaConfig {

    public static final String API_KEY_PROP = "nova.api.key";
    public static final String API_KEY_ENV = "NOVA_API_KEY";

    public static final String PROVIDER_PROP = "nova.provider";
    public static final String PROVIDER_ENV = "NOVA_PROVIDER";

    public static final String TIMEOUT_PROP = "nova.timeout";
    public static final String TIMEOUT_ENV = "NOVA_TIMEOUT";

    public static final String MODEL_PROP = "nova.model";
    public static final String MODEL_ENV = "NOVA_MODEL";

    public static Optional<String> getApiKey() {
        return getPropertyOrEnv(API_KEY_PROP, API_KEY_ENV);
    }

    public static Optional<String> getProvider() {
        return getPropertyOrEnv(PROVIDER_PROP, PROVIDER_ENV);
    }

    public static Optional<String> getModel() {
        return getPropertyOrEnv(MODEL_PROP, MODEL_ENV);
    }

    public static Duration getTimeout() {
        return getPropertyOrEnv(TIMEOUT_PROP, TIMEOUT_ENV)
                .map(val -> {
                    try {
                        return Duration.ofSeconds(Long.parseLong(val));
                    } catch (NumberFormatException e) {
                        return Duration.ofSeconds(60);
                    }
                })
                .orElse(Duration.ofSeconds(60));
    }

    public static Optional<String> getPropertyOrEnv(String propertyName, String envName) {
        String propValue = System.getProperty(propertyName);
        if (propValue != null && !propValue.isBlank()) {
            return Optional.of(propValue.trim());
        }

        String envValue = System.getenv(envName);
        if (envValue != null && !envValue.isBlank()) {
            return Optional.of(envValue.trim());
        }

        return Optional.empty();
    }
}
