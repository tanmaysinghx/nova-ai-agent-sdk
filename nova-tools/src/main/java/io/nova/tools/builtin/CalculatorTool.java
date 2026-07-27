package io.nova.tools.builtin;

import io.nova.core.tool.Tool;
import io.nova.core.tool.ToolResult;
import io.nova.core.tool.ToolSpecification;

import java.util.List;
import java.util.Map;

/**
 * Built-in Calculator Tool supporting basic arithmetic (+, -, *, /).
 */
public class CalculatorTool implements Tool {

    @Override
    public String name() {
        return "calculator";
    }

    @Override
    public String description() {
        return "Executes basic arithmetic operations (add, subtract, multiply, divide)";
    }

    @Override
    public ToolResult execute(Map<String, Object> input) {
        if (input == null || !input.containsKey("operation")) {
            return ToolResult.failure("Missing 'operation' parameter (add, subtract, multiply, divide)");
        }

        String op = input.get("operation").toString().toLowerCase();
        double a = parseDouble(input.get("a"));
        double b = parseDouble(input.get("b"));

        return switch (op) {
            case "add", "+" -> ToolResult.success(String.valueOf(a + b));
            case "subtract", "-" -> ToolResult.success(String.valueOf(a - b));
            case "multiply", "*" -> ToolResult.success(String.valueOf(a * b));
            case "divide", "/" -> {
                if (b == 0) {
                    yield ToolResult.failure("Division by zero");
                }
                yield ToolResult.success(String.valueOf(a / b));
            }
            default -> ToolResult.failure("Unsupported operation: " + op);
        };
    }

    @Override
    public ToolSpecification specification() {
        return new ToolSpecification(
                name(),
                description(),
                Map.of(
                        "type", "object",
                        "properties", Map.of(
                                "operation", Map.of("type", "string", "description", "add, subtract, multiply, divide"),
                                "a", Map.of("type", "number", "description", "First operand"),
                                "b", Map.of("type", "number", "description", "Second operand")
                        ),
                        "required", List.of("operation", "a", "b")
                )
        );
    }

    private double parseDouble(Object val) {
        if (val instanceof Number n) {
            return n.doubleValue();
        }
        return val != null ? Double.parseDouble(val.toString()) : 0.0;
    }
}
