package io.nova.openai;

import io.nova.core.exception.AuthenticationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OpenAIProviderTest {

    @Test
    @DisplayName("Should initialize with specified Builder parameters")
    void testBuilderInitialization() {
        OpenAIProvider provider = OpenAIProvider.builder("sk-test-key")
                .model("gpt-4o-mini")
                .build();

        assertNotNull(provider);
        assertEquals("openai", provider.providerName());
    }

    @Test
    @DisplayName("Should throw AuthenticationException when API key is blank")
    void testBlankApiKeyValidation() {
        assertThrows(AuthenticationException.class, () -> OpenAIProvider.builder("").build());
        assertThrows(AuthenticationException.class, () -> OpenAIProvider.builder(null).build());
    }
}
