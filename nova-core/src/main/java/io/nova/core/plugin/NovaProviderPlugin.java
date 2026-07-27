package io.nova.core.plugin;

import io.nova.core.provider.LlmProvider;

/**
 * SPI interface allowing external JARs to register LLM providers via Java ServiceLoader.
 */
public interface NovaProviderPlugin {
    String name();
    LlmProvider createProvider();
}
