package io.nova.ollama;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OllamaProviderTest {

    @Test
    @DisplayName("Should initialize OllamaProvider with default builder values")
    void testOllamaBuilderDefaults() {
        OllamaProvider provider = OllamaProvider.builder()
                .model("mistral")
                .baseUrl("http://localhost:11434")
                .build();

        assertNotNull(provider);
        assertEquals("ollama", provider.providerName());
    }
}
