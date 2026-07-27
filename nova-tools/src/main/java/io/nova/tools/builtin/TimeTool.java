package io.nova.tools.builtin;

import io.nova.core.tool.Tool;
import io.nova.core.tool.ToolResult;
import io.nova.core.tool.ToolSpecification;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * Built-in Time Tool providing current time and date in specified timezone.
 */
public class TimeTool implements Tool {

    @Override
    public String name() {
        return "time";
    }

    @Override
    public String description() {
        return "Returns current date and time in ISO format or specified timezone";
    }

    @Override
    public ToolResult execute(Map<String, Object> input) {
        String zoneStr = (input != null && input.containsKey("timezone")) ? input.get("timezone").toString() : "UTC";
        try {
            ZoneId zoneId = ZoneId.of(zoneStr);
            ZonedDateTime now = ZonedDateTime.now(zoneId);
            String formatted = now.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
            return ToolResult.success(formatted);
        } catch (Exception e) {
            return ToolResult.failure("Invalid timezone '" + zoneStr + "': " + e.getMessage());
        }
    }

    @Override
    public ToolSpecification specification() {
        return new ToolSpecification(
                name(),
                description(),
                Map.of(
                        "type", "object",
                        "properties", Map.of(
                                "timezone", Map.of("type", "string", "description", "Timezone ID (e.g. UTC, America/New_York, Asia/Tokyo)")
                        )
                )
        );
    }
}
