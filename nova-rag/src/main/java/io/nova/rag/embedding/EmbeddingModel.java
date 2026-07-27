package io.nova.rag.embedding;

import io.nova.rag.Document;

import java.util.List;

/**
 * Interface for generating vector embeddings from text.
 */
public interface EmbeddingModel {

    float[] embed(String text);

    default List<Document> embedAll(List<Document> documents) {
        if (documents == null) return List.of();
        return documents.stream()
                .map(doc -> doc.withEmbedding(embed(doc.text())))
                .toList();
    }
}
