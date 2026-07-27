package io.nova.rag;

import java.util.Arrays;
import java.util.Map;
import java.util.Objects;

/**
 * Record representing a text document chunk and optional vector embedding.
 */
public record Document(
        String id,
        String text,
        Map<String, Object> metadata,
        float[] embedding
) {
    public Document {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(text, "text must not be null");
        metadata = metadata != null ? Map.copyOf(metadata) : Map.of();
    }

    public static Document of(String id, String text) {
        return new Document(id, text, Map.of(), null);
    }

    public static Document of(String id, String text, Map<String, Object> metadata) {
        return new Document(id, text, metadata, null);
    }

    public Document withEmbedding(float[] embedding) {
        return new Document(id, text, metadata, embedding);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Document document = (Document) o;
        return Objects.equals(id, document.id) &&
                Objects.equals(text, document.text) &&
                Objects.equals(metadata, document.metadata) &&
                Arrays.equals(embedding, document.embedding);
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(id, text, metadata);
        result = 31 * result + Arrays.hashCode(embedding);
        return result;
    }
}
