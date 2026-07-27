package io.nova.core.exception;

public class ToolExecutionException extends NovaException {
    private final String toolName;

    public ToolExecutionException(String toolName, String message) {
        super("Tool [" + toolName + "] failed: " + message);
        this.toolName = toolName;
    }

    public ToolExecutionException(String toolName, String message, Throwable cause) {
        super("Tool [" + toolName + "] failed: " + message, cause);
        this.toolName = toolName;
    }

    public String getToolName() {
        return toolName;
    }
}
