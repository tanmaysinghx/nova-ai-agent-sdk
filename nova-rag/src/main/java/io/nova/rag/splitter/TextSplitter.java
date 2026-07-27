package io.nova.rag.splitter;

import io.nova.rag.Document;

import java.util.List;

/**
 * Interface for splitting documents into smaller chunks.
 */
public interface TextSplitter {
    List<Document> split(Document document);

    default List<Document> splitAll(List<Document> documents) {
        if (documents == null) return List.of();
        return documents.stream().flatMap(doc -> split(doc).stream()).toList();
    }
}
