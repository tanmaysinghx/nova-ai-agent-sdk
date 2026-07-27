package io.nova.rag.vector;

import io.nova.rag.Document;
import io.nova.rag.embedding.EmbeddingModel;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Context retriever augmenting prompts with retrieved document content.
 */
public class RagRetriever {

    private final EmbeddingModel embeddingModel;
    private final VectorStore vectorStore;
    private final int topK;

    public RagRetriever(EmbeddingModel embeddingModel, VectorStore vectorStore, int topK) {
        this.embeddingModel = embeddingModel;
        this.vectorStore = vectorStore;
        this.topK = topK > 0 ? topK : 3;
    }

    public List<Document> retrieve(String query) {
        float[] queryEmbedding = embeddingModel.embed(query);
        return vectorStore.search(queryEmbedding, topK);
    }

    public String retrieveAndFormat(String query) {
        List<Document> docs = retrieve(query);
        if (docs.isEmpty()) {
            return "";
        }

        return docs.stream()
                .map(Document::text)
                .collect(Collectors.joining("\n---\n", "Context information:\n---\n", "\n---"));
    }
}
