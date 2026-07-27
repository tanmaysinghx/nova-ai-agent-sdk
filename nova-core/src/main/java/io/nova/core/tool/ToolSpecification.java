package io.nova.core.tool;

import java.util.Map;

/**
 * Metadata specification describing a tool's JSON schema parameter definition.
 */
public record ToolSpecification(
        String name,
        String description,
        Map<String, Object> parametersJsonSchema
) {
    public ToolSpecification {
        if (parametersJsonSchema == null) {
            parametersJsonSchema = Map.of("type", "object", "properties", Map.of());
        }
    }
}
