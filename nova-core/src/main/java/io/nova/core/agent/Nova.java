package io.nova.core.agent;

import io.nova.core.memory.Memory;
import io.nova.core.metrics.MetricsHook;
import io.nova.core.provider.LlmProvider;
import io.nova.core.resilience.RateLimiter;
import io.nova.core.resilience.RetryPolicy;
import io.nova.core.tool.Tool;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Entry point for building NovaAgent instances with a fluent API.
 */
public class Nova {

    private Nova() {}

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private LlmProvider provider;
        private Memory memory;
        private final List<Tool> tools = new ArrayList<>();
        private String systemPrompt;
        private RetryPolicy retryPolicy;
        private RateLimiter rateLimiter;
        private final List<MetricsHook> metricsHooks = new ArrayList<>();

        public Builder provider(LlmProvider provider) {
            this.provider = provider;
            return this;
        }

        public Builder memory(Memory memory) {
            this.memory = memory;
            return this;
        }

        public Builder tool(Tool tool) {
            if (tool != null) {
                this.tools.add(tool);
            }
            return this;
        }

        public Builder tools(List<Tool> tools) {
            if (tools != null) {
                this.tools.addAll(tools);
            }
            return this;
        }

        public Builder systemPrompt(String systemPrompt) {
            this.systemPrompt = systemPrompt;
            return this;
        }

        public Builder retryPolicy(RetryPolicy retryPolicy) {
            this.retryPolicy = retryPolicy;
            return this;
        }

        public Builder rateLimiter(RateLimiter rateLimiter) {
            this.rateLimiter = rateLimiter;
            return this;
        }

        public Builder metricsHook(MetricsHook metricsHook) {
            if (metricsHook != null) {
                this.metricsHooks.add(metricsHook);
            }
            return this;
        }

        public NovaAgent build() {
            Objects.requireNonNull(provider, "Provider must be specified for NovaAgent");
            return new DefaultNovaAgent(provider, memory, tools, systemPrompt, retryPolicy, rateLimiter, metricsHooks);
        }
    }
}
