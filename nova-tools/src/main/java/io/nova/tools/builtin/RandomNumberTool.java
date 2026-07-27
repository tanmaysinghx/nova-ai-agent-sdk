package io.nova.tools.builtin;

import io.nova.core.tool.Tool;
import io.nova.core.tool.ToolResult;
import io.nova.core.tool.ToolSpecification;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Built-in Random Number Tool generating pseudo-random integers within a range.
 */
public class RandomNumberTool implements Tool {

    @Override
    public String name() {
        return "random_number";
    }

    @Override
    public String description() {
        return "Generates a random integer within a specified min and max range";
    }

    @Override
    public ToolResult execute(Map<String, Object> input) {
        int min = (input != null && input.containsKey("min")) ? parseInt(input.get("min")) : 1;
        int max = (input != null && input.containsKey("max")) ? parseInt(input.get("max")) : 100;

        if (min > max) {
            return ToolResult.failure("min must be less than or equal to max");
        }

        int val = ThreadLocalRandom.current().nextInt(min, max + 1);
        return ToolResult.success(String.valueOf(val));
    }

    @Override
    public ToolSpecification specification() {
        return new ToolSpecification(
                name(),
                description(),
                Map.of(
                        "type", "object",
                        "properties", Map.of(
                                "min", Map.of("type", "integer", "description", "Minimum value (inclusive)"),
                                "max", Map.of("type", "integer", "description", "Maximum value (inclusive)")
                        ),
                        "required", List.of("min", "max")
                )
        );
    }

    private int parseInt(Object val) {
        if (val instanceof Number n) {
            return n.intValue();
        }
        return Integer.parseInt(val.toString());
    }
}
