package io.nova.http;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.function.Consumer;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Parser for Server-Sent Events (SSE) streams.
 */
public class SseParser {

    /**
     * Parses an InputStream into a Stream of SseEvent instances.
     *
     * @param inputStream the input stream to parse
     * @return a stream of SseEvent objects
     */
    public Stream<SseEvent> parse(InputStream inputStream) {
        Objects.requireNonNull(inputStream, "inputStream must not be null");
        BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
        
        Spliterator<SseEvent> spliterator = new Spliterators.AbstractSpliterator<>(
                Long.MAX_VALUE, Spliterator.ORDERED | Spliterator.NONNULL) {

            private String currentEvent = "message";
            private String currentId = null;
            private final StringBuilder dataBuffer = new StringBuilder();

            @Override
            public boolean tryAdvance(Consumer<? super SseEvent> action) {
                try {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (line.isEmpty() || line.isBlank()) {
                            if (dataBuffer.length() > 0) {
                                String data = dataBuffer.toString().trim();
                                SseEvent event = new SseEvent(currentEvent, data, currentId);
                                dataBuffer.setLength(0);
                                currentEvent = "message";
                                currentId = null;
                                action.accept(event);
                                return true;
                            }
                            continue;
                        }

                        if (line.startsWith(":")) {
                            // SSE comment, ignore
                            continue;
                        }

                        int colonIdx = line.indexOf(':');
                        String field;
                        String value;
                        if (colonIdx != -1) {
                            field = line.substring(0, colonIdx).trim();
                            value = line.substring(colonIdx + 1);
                            if (value.startsWith(" ")) {
                                value = value.substring(1);
                            }
                        } else {
                            field = line.trim();
                            value = "";
                        }

                        switch (field) {
                            case "event" -> currentEvent = value;
                            case "id" -> currentId = value;
                            case "data" -> {
                                if (dataBuffer.length() > 0) {
                                    dataBuffer.append("\n");
                                }
                                dataBuffer.append(value);
                            }
                            default -> {
                                // Ignore unhandled SSE fields (e.g. retry)
                            }
                        }
                    }

                    // Flush any remaining event at EOF
                    if (dataBuffer.length() > 0) {
                        String data = dataBuffer.toString().trim();
                        SseEvent event = new SseEvent(currentEvent, data, currentId);
                        dataBuffer.setLength(0);
                        action.accept(event);
                        return true;
                    }
                } catch (Exception e) {
                    throw new RuntimeException("Error reading SSE stream", e);
                }
                return false;
            }
        };

        return StreamSupport.stream(spliterator, false).onClose(() -> {
            try {
                reader.close();
            } catch (Exception ignored) {
            }
        });
    }
}
