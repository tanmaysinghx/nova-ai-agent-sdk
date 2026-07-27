package io.nova.tools.builtin;

import io.nova.core.tool.Tool;
import io.nova.core.tool.ToolResult;
import io.nova.core.tool.ToolSpecification;

import java.util.List;
import java.util.Map;

/**
 * Built-in Weather Tool providing current weather information for a specified location.
 */
public class WeatherTool implements Tool {

    @Override
    public String name() {
        return "weather";
    }

    @Override
    public String description() {
        return "Gets current weather reports and temperature for a given city or location";
    }

    @Override
    public ToolResult execute(Map<String, Object> input) {
        if (input == null || !input.containsKey("location")) {
            return ToolResult.failure("Missing 'location' parameter");
        }

        String location = input.get("location").toString();
        // Demonstration response for weather tool
        return ToolResult.success("The weather in " + location + " is Sunny with 24°C temperature.");
    }

    @Override
    public ToolSpecification specification() {
        return new ToolSpecification(
                name(),
                description(),
                Map.of(
                        "type", "object",
                        "properties", Map.of(
                                "location", Map.of("type", "string", "description", "City or location name (e.g. San Francisco, CA)")
                        ),
                        "required", List.of("location")
                )
        );
    }
}
