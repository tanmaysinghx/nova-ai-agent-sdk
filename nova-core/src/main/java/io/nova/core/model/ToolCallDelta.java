package io.nova.core.model;

/**
 * Represents a streaming chunk of a tool call request.
 *
 * @param index          index of the tool call in streaming list
 * @param id             tool call ID (or partial ID)
 * @param name           tool name (or partial name)
 * @param argumentsDelta partial JSON string of tool arguments
 */
public record ToolCallDelta(int index, String id, String name, String argumentsDelta) {
}
