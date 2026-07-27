package io.nova.core.tool;

import java.util.Map;

/**
 * Interface representing a tool capability available to the AI agent.
 */
public interface Tool {

    /**
     * Unique name identifying the tool.
     *
     * @return tool name
     */
    String name();

    /**
     * Description of what the tool does and when it should be invoked.
     *
     * @return tool description
     */
    String description();

    /**
     * Executes the tool with input arguments.
     *
     * @param input key-value arguments map
     * @return ToolResult
     */
    ToolResult execute(Map<String, Object> input);

    /**
     * Returns JSON Schema metadata for parameters.
     *
     * @return ToolSpecification
     */
    default ToolSpecification specification() {
        return new ToolSpecification(name(), description(), Map.of("type", "object", "properties", Map.of()));
    }
}
