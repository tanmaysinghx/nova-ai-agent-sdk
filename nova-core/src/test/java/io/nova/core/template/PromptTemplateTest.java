package io.nova.core.template;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PromptTemplateTest {

    @Test
    @DisplayName("Should render variables accurately")
    void testRenderVariables() {
        PromptTemplate template = PromptTemplate.of("Hello {{name}}, today is {{date}}");
        String result = template.render(Map.of("name", "Alice", "date", "Monday"));
        assertEquals("Hello Alice, today is Monday", result);
    }

    @Test
    @DisplayName("Should preserve unmatched variables when missing from input map")
    void testMissingVariables() {
        PromptTemplate template = PromptTemplate.of("Hello {{name}}, location {{city}}");
        String result = template.render(Map.of("name", "Bob"));
        assertEquals("Hello Bob, location {{city}}", result);
    }

    @Test
    @DisplayName("Should return original template when variables map is empty")
    void testEmptyMap() {
        PromptTemplate template = PromptTemplate.of("Static text");
        assertEquals("Static text", template.render(Map.of()));
    }
}
