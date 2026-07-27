package io.nova.core.model;

/**
 * Message containing the execution output of a tool.
 *
 * @param toolCallId ID of the tool call this response responds to
 * @param toolName   Name of the tool executed
 * @param content    Output of the tool execution
 */
public record ToolResponseMessage(String toolCallId, String toolName, String content) implements ChatMessage {

    @Override
    public Role role() {
        return Role.TOOL;
    }

    public static ToolResponseMessage of(String toolCallId, String toolName, String content) {
        return new ToolResponseMessage(toolCallId, toolName, content);
    }
}
