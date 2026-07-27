package io.nova.springboot;

import io.nova.core.agent.NovaAgent;
import io.nova.core.memory.Memory;
import io.nova.core.provider.LlmProvider;
import io.nova.tools.ToolRegistry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NovaAutoConfigurationTest {

    @Test
    @DisplayName("Should instantiate NovaAutoConfiguration beans")
    void testAutoConfigurationBeans() {
        NovaAutoConfiguration config = new NovaAutoConfiguration();
        NovaProperties props = new NovaProperties();
        props.setApiKey("test-key");
        props.setModel("gpt-4o-mini");
        props.setSystemPrompt("Test system prompt");

        LlmProvider provider = config.llmProvider(props);
        assertNotNull(provider);
        assertEquals("openai", provider.providerName());

        Memory memory = config.memory();
        assertNotNull(memory);

        ToolRegistry toolRegistry = config.toolRegistry(List.of());
        assertNotNull(toolRegistry);

        NovaAgent agent = config.novaAgent(provider, memory, toolRegistry, props);
        assertNotNull(agent);
    }

    @Test
    @DisplayName("Should bind custom properties from NovaProperties setters")
    void testCustomPropertiesBinding() {
        NovaProperties props = new NovaProperties();
        props.setApiKey("key-123");
        props.setProvider("openai");
        props.setModel("gpt-4o");
        props.setTimeout(Duration.ofSeconds(30));
        props.setSystemPrompt("You are an assistant");

        assertEquals("key-123", props.getApiKey());
        assertEquals("openai", props.getProvider());
        assertEquals("gpt-4o", props.getModel());
        assertEquals(Duration.ofSeconds(30), props.getTimeout());
        assertEquals("You are an assistant", props.getSystemPrompt());
    }
}
