package io.nova.core.agent;

import io.nova.core.model.ChatChunk;
import io.nova.core.model.ToolCallDelta;

import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * Reactive Fluent Stream Response builder and handler.
 */
public class StreamResponse {

    private final Stream<ChatChunk> stream;
    private Consumer<String> tokenConsumer = t -> {};
    private Consumer<ToolCallDelta> toolCallConsumer = tc -> {};
    private Consumer<Throwable> errorConsumer = Throwable::printStackTrace;
    private Runnable completeRunnable = () -> {};

    public StreamResponse(Stream<ChatChunk> stream) {
        this.stream = stream;
    }

    public StreamResponse onToken(Consumer<String> consumer) {
        if (consumer != null) {
            this.tokenConsumer = consumer;
        }
        return this;
    }

    public StreamResponse onToolCall(Consumer<ToolCallDelta> consumer) {
        if (consumer != null) {
            this.toolCallConsumer = consumer;
        }
        return this;
    }

    public StreamResponse onError(Consumer<Throwable> consumer) {
        if (consumer != null) {
            this.errorConsumer = consumer;
        }
        return this;
    }

    public StreamResponse onComplete(Runnable runnable) {
        if (runnable != null) {
            this.completeRunnable = runnable;
        }
        return this;
    }

    /**
     * Starts consuming the stream in a Virtual Thread.
     *
     * @return CompletableFuture completing when the stream finishes.
     */
    public CompletableFuture<Void> start() {
        return CompletableFuture.runAsync(() -> {
            try (stream) {
                stream.forEach(chunk -> {
                    if (chunk.deltaContent() != null && !chunk.deltaContent().isEmpty()) {
                        tokenConsumer.accept(chunk.deltaContent());
                    }
                    if (chunk.toolCallDeltas() != null && !chunk.toolCallDeltas().isEmpty()) {
                        chunk.toolCallDeltas().forEach(toolCallConsumer);
                    }
                });
                completeRunnable.run();
            } catch (Throwable t) {
                errorConsumer.accept(t);
            }
        });
    }

    /**
     * Synchronously blocks until the stream finishes.
     */
    public void blockingGet() {
        start().join();
    }
}
