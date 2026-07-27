package io.nova.tools;

import io.nova.core.tool.Tool;
import io.nova.core.tool.ToolResult;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registry for discovering, registering, and invoking Tools.
 */
public class ToolRegistry {

    private final Map<String, Tool> tools = new ConcurrentHashMap<>();

    public static ToolRegistry create() {
        return new ToolRegistry();
    }

    public ToolRegistry register(Tool tool) {
        if (tool != null) {
            tools.put(tool.name(), tool);
        }
        return this;
    }

    public Optional<Tool> getTool(String name) {
        return Optional.ofNullable(tools.get(name));
    }

    public List<Tool> getTools() {
        return List.copyOf(tools.values());
    }

    public ToolResult execute(String toolName, Map<String, Object> input) {
        Tool tool = tools.get(toolName);
        if (tool == null) {
            return ToolResult.failure("Tool [" + toolName + "] not found in registry");
        }
        try {
            return tool.execute(input);
        } catch (Exception e) {
            return ToolResult.failure("Execution error in tool [" + toolName + "]: " + e.getMessage());
        }
    }
}
