package io.nova.rag.vector;

import io.nova.rag.Document;

import java.util.*;

/**
 * In-memory vector store performing cosine similarity vector search.
 */
public class InMemoryVectorStore implements VectorStore {

    private final List<Document> storage = Collections.synchronizedList(new ArrayList<>());

    public static InMemoryVectorStore create() {
        return new InMemoryVectorStore();
    }

    @Override
    public void add(Document document) {
        if (document != null && document.embedding() != null) {
            storage.add(document);
        }
    }

    @Override
    public List<Document> search(float[] queryEmbedding, int topK) {
        if (queryEmbedding == null || topK <= 0) {
            return List.of();
        }

        synchronized (storage) {
            return storage.stream()
                    .map(doc -> new ScoredDocument(doc, cosineSimilarity(queryEmbedding, doc.embedding())))
                    .sorted(Comparator.comparingDouble(ScoredDocument::score).reversed())
                    .limit(topK)
                    .map(ScoredDocument::document)
                    .toList();
        }
    }

    private double cosineSimilarity(float[] vectorA, float[] vectorB) {
        if (vectorA == null || vectorB == null || vectorA.length != vectorB.length) {
            return 0.0;
        }

        double dotProduct = 0.0;
        double normA = 0.0;
        double normB = 0.0;

        for (int i = 0; i < vectorA.length; i++) {
            dotProduct += vectorA[i] * vectorB[i];
            normA += vectorA[i] * vectorA[i];
            normB += vectorB[i] * vectorB[i];
        }

        if (normA == 0.0 || normB == 0.0) {
            return 0.0;
        }

        return dotProduct / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    private record ScoredDocument(Document document, double score) {}
}
