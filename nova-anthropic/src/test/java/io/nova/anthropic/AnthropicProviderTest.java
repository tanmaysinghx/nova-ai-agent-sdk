package io.nova.anthropic;

import io.nova.core.exception.AuthenticationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AnthropicProviderTest {

    @Test
    @DisplayName("Should initialize AnthropicProvider with Builder parameters")
    void testBuilderInitialization() {
        AnthropicProvider provider = AnthropicProvider.builder("test-key")
                .model("claude-3-haiku-20240307")
                .build();

        assertNotNull(provider);
        assertEquals("anthropic", provider.providerName());
    }

    @Test
    @DisplayName("Should throw AuthenticationException for blank API key")
    void testBlankApiKey() {
        assertThrows(AuthenticationException.class, () -> AnthropicProvider.builder("").build());
    }
}
