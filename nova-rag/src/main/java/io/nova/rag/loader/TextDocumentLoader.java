package io.nova.rag.loader;

import io.nova.rag.Document;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Loads text content directly into a Document.
 */
public class TextDocumentLoader implements DocumentLoader {

    private final String text;
    private final Map<String, Object> metadata;

    public TextDocumentLoader(String text, Map<String, Object> metadata) {
        this.text = text != null ? text : "";
        this.metadata = metadata != null ? Map.copyOf(metadata) : Map.of();
    }

    public static TextDocumentLoader fromText(String text) {
        return new TextDocumentLoader(text, Map.of());
    }

    public static TextDocumentLoader fromText(String text, Map<String, Object> metadata) {
        return new TextDocumentLoader(text, metadata);
    }

    @Override
    public List<Document> load() {
        return List.of(Document.of(UUID.randomUUID().toString(), text, metadata));
    }
}
