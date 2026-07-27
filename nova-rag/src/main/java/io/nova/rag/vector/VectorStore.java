package io.nova.rag.vector;

import io.nova.rag.Document;

import java.util.List;

/**
 * Interface for storing document embeddings and querying top-K similar documents.
 */
public interface VectorStore {

    void add(Document document);

    default void addAll(List<Document> documents) {
        if (documents != null) {
            documents.forEach(this::add);
        }
    }

    List<Document> search(float[] queryEmbedding, int topK);
}
