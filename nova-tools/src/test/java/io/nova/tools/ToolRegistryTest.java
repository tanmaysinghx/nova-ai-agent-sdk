package io.nova.tools;

import io.nova.core.tool.ToolResult;
import io.nova.tools.builtin.CalculatorTool;
import io.nova.tools.builtin.RandomNumberTool;
import io.nova.tools.builtin.TimeTool;
import io.nova.tools.builtin.WeatherTool;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ToolRegistryTest {

    @Test
    @DisplayName("Should register and execute CalculatorTool")
    void testCalculatorTool() {
        ToolRegistry registry = ToolRegistry.create().register(new CalculatorTool());

        ToolResult result = registry.execute("calculator", Map.of("operation", "add", "a", 10, "b", 5));
        assertTrue(result.success());
        assertEquals("15.0", result.result());
    }

    @Test
    @DisplayName("Should execute WeatherTool")
    void testWeatherTool() {
        WeatherTool weatherTool = new WeatherTool();
        ToolResult result = weatherTool.execute(Map.of("location", "Tokyo"));
        assertTrue(result.success());
        assertTrue(result.result().contains("Tokyo"));
    }

    @Test
    @DisplayName("Should execute TimeTool")
    void testTimeTool() {
        TimeTool timeTool = new TimeTool();
        ToolResult result = timeTool.execute(Map.of("timezone", "UTC"));
        assertTrue(result.success());
        assertNotNull(result.result());
    }

    @Test
    @DisplayName("Should execute RandomNumberTool")
    void testRandomNumberTool() {
        RandomNumberTool randTool = new RandomNumberTool();
        ToolResult result = randTool.execute(Map.of("min", 10, "max", 20));
        assertTrue(result.success());
        int val = Integer.parseInt(result.result());
        assertTrue(val >= 10 && val <= 20);
    }
}
