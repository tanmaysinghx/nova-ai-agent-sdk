package io.nova.springboot;

import io.nova.core.agent.Nova;
import io.nova.core.agent.NovaAgent;
import io.nova.core.memory.Memory;
import io.nova.core.provider.LlmProvider;
import io.nova.core.tool.Tool;
import io.nova.memory.InMemoryMemory;
import io.nova.openai.OpenAIProvider;
import io.nova.tools.ToolRegistry;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import java.util.List;

/**
 * Spring Boot Auto-Configuration for Nova AI Agent SDK.
 */
@AutoConfiguration
@EnableConfigurationProperties(NovaProperties.class)
public class NovaAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public LlmProvider llmProvider(NovaProperties properties) {
        String apiKey = properties.getApiKey() != null ? properties.getApiKey() : "mock-key";
        OpenAIProvider.Builder builder = OpenAIProvider.builder(apiKey);
        if (properties.getModel() != null) {
            builder.model(properties.getModel());
        }
        if (properties.getBaseUrl() != null) {
            builder.baseUrl(properties.getBaseUrl());
        }
        if (properties.getTimeout() != null) {
            builder.timeout(properties.getTimeout());
        }
        return builder.build();
    }

    @Bean
    @ConditionalOnMissingBean
    public Memory memory() {
        return InMemoryMemory.create();
    }

    @Bean
    @ConditionalOnMissingBean
    public ToolRegistry toolRegistry(List<Tool> tools) {
        ToolRegistry registry = ToolRegistry.create();
        if (tools != null) {
            tools.forEach(registry::register);
        }
        return registry;
    }

    @Bean
    @ConditionalOnMissingBean
    public NovaAgent novaAgent(LlmProvider provider, Memory memory, ToolRegistry toolRegistry, NovaProperties properties) {
        Nova.Builder builder = Nova.builder()
                .provider(provider)
                .memory(memory)
                .tools(toolRegistry.getTools());

        if (properties.getSystemPrompt() != null) {
            builder.systemPrompt(properties.getSystemPrompt());
        }

        return builder.build();
    }
}
