package io.nova.rag.loader;

import io.nova.rag.Document;

import java.util.List;

/**
 * Interface for loading documents from various raw sources (files, web pages, strings).
 */
public interface DocumentLoader {
    List<Document> load();
}
