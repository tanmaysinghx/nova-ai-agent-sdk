package io.nova.core.template;

import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Prompt Template supporting variable interpolation with double curly braces {{variableName}}.
 */
public record PromptTemplate(String template) {

    private static final Pattern VARIABLE_PATTERN = Pattern.compile("\\{\\{\\s*([a-zA-Z0-9_.-]+)\\s*\\}\\}");

    public PromptTemplate {
        Objects.requireNonNull(template, "template must not be null");
    }

    public static PromptTemplate of(String template) {
        return new PromptTemplate(template);
    }

    /**
     * Renders the template by replacing {{variable}} placeholders with values from the given map.
     *
     * @param variables map of variable names to values
     * @return rendered template string
     */
    public String render(Map<String, ?> variables) {
        if (variables == null || variables.isEmpty()) {
            return template;
        }

        Matcher matcher = VARIABLE_PATTERN.matcher(template);
        StringBuilder sb = new StringBuilder();

        while (matcher.find()) {
            String varName = matcher.group(1);
            Object value = variables.get(varName);
            String replacement = value != null ? Matcher.quoteReplacement(value.toString()) : matcher.group(0);
            matcher.appendReplacement(sb, replacement);
        }
        matcher.appendTail(sb);

        return sb.toString();
    }
}
