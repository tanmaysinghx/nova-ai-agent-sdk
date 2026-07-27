package io.nova.core.tool;

/**
 * Represents the execution outcome of a Tool.
 *
 * @param success      true if execution succeeded
 * @param result       result string payload
 * @param errorMessage error message if execution failed
 */
public record ToolResult(boolean success, String result, String errorMessage) {

    public static ToolResult success(String result) {
        return new ToolResult(true, result, null);
    }

    public static ToolResult failure(String errorMessage) {
        return new ToolResult(false, null, errorMessage);
    }
}
