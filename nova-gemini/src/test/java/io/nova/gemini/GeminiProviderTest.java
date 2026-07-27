package io.nova.gemini;

import io.nova.core.exception.AuthenticationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GeminiProviderTest {

    @Test
    @DisplayName("Should initialize with specified Builder parameters")
    void testBuilderInitialization() {
        GeminiProvider provider = GeminiProvider.builder("test-key")
                .model("gemini-1.5-pro")
                .build();

        assertNotNull(provider);
        assertEquals("gemini", provider.providerName());
    }

    @Test
    @DisplayName("Should throw AuthenticationException when API key is blank")
    void testBlankApiKeyValidation() {
        assertThrows(AuthenticationException.class, () -> GeminiProvider.builder("").build());
    }
}
