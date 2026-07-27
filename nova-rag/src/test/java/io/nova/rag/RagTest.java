package io.nova.rag;

import io.nova.rag.embedding.SimpleEmbeddingModel;
import io.nova.rag.loader.TextDocumentLoader;
import io.nova.rag.splitter.RecursiveCharacterTextSplitter;
import io.nova.rag.vector.InMemoryVectorStore;
import io.nova.rag.vector.RagRetriever;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RagTest {

    @Test
    @DisplayName("Full RAG pipeline: Loading -> Splitting -> Embedding -> Vector Search -> Context Retrieval")
    void testRagPipeline() {
        String fullText = """
                Nova AI Agent SDK is a modern Java 25 library.
                It supports multi-LLM providers such as OpenAI, Gemini, Anthropic, and Ollama.
                Virtual Threads are utilized for high concurrency.
                """;

        TextDocumentLoader loader = TextDocumentLoader.fromText(fullText);
        List<Document> loadedDocs = loader.load();
        assertEquals(1, loadedDocs.size());

        RecursiveCharacterTextSplitter splitter = new RecursiveCharacterTextSplitter(50, 10);
        List<Document> chunks = splitter.splitAll(loadedDocs);
        assertTrue(chunks.size() >= 2);

        SimpleEmbeddingModel embeddingModel = new SimpleEmbeddingModel();
        List<Document> embeddedChunks = embeddingModel.embedAll(chunks);

        InMemoryVectorStore vectorStore = InMemoryVectorStore.create();
        vectorStore.addAll(embeddedChunks);

        RagRetriever retriever = new RagRetriever(embeddingModel, vectorStore, 2);
        List<Document> results = retriever.retrieve("Virtual Threads concurrency");

        assertFalse(results.isEmpty());
        assertTrue(results.get(0).text().toLowerCase().contains("concurrency") || results.get(0).text().toLowerCase().contains("threads"));

        String context = retriever.retrieveAndFormat("OpenAI provider");
        assertTrue(context.contains("Context information"));
    }
}
