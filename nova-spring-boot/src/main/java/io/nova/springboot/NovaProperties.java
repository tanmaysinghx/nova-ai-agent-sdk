package io.nova.springboot;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Configuration properties for Nova AI Agent SDK binding to "nova.*".
 */
@ConfigurationProperties(prefix = "nova")
public class NovaProperties {

    /**
     * API key for the LLM provider.
     */
    private String apiKey;

    /**
     * Provider name: "openai", "gemini", "ollama", or "anthropic".
     */
    private String provider = "openai";

    /**
     * Model name (e.g. gpt-4o, gemini-1.5-flash, llama3, claude-3-5-sonnet-20241022).
     */
    private String model;

    /**
     * Custom base URL endpoint.
     */
    private String baseUrl;

    /**
     * Request timeout duration.
     */
    private Duration timeout = Duration.ofSeconds(60);

    /**
     * Default system prompt instructions.
     */
    private String systemPrompt;

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public Duration getTimeout() {
        return timeout;
    }

    public void setTimeout(Duration timeout) {
        this.timeout = timeout;
    }

    public String getSystemPrompt() {
        return systemPrompt;
    }

    public void setSystemPrompt(String systemPrompt) {
        this.systemPrompt = systemPrompt;
    }
}
