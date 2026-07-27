package io.nova.rag.splitter;

import io.nova.rag.Document;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Splits documents recursively by paragraphs, sentences, and words based on max chunk size.
 */
public class RecursiveCharacterTextSplitter implements TextSplitter {

    private final int chunkSize;
    private final int chunkOverlap;
    private final List<String> separators;

    public RecursiveCharacterTextSplitter(int chunkSize, int chunkOverlap) {
        this(chunkSize, chunkOverlap, List.of("\n\n", "\n", " ", ""));
    }

    public RecursiveCharacterTextSplitter(int chunkSize, int chunkOverlap, List<String> separators) {
        if (chunkSize <= 0) {
            throw new IllegalArgumentException("chunkSize must be positive");
        }
        if (chunkOverlap < 0 || chunkOverlap >= chunkSize) {
            throw new IllegalArgumentException("chunkOverlap must be non-negative and less than chunkSize");
        }
        this.chunkSize = chunkSize;
        this.chunkOverlap = chunkOverlap;
        this.separators = separators != null ? List.copyOf(separators) : List.of("\n\n", "\n", " ", "");
    }

    @Override
    public List<Document> split(Document document) {
        if (document == null || document.text() == null || document.text().isBlank()) {
            return List.of();
        }

        List<String> textChunks = splitText(document.text());
        List<Document> result = new ArrayList<>();

        for (int i = 0; i < textChunks.size(); i++) {
            String chunkId = document.id() + "_chunk_" + i;
            result.add(new Document(chunkId, textChunks.get(i), document.metadata(), null));
        }

        return result;
    }

    private List<String> splitText(String text) {
        if (text.length() <= chunkSize) {
            return List.of(text);
        }

        List<String> chunks = new ArrayList<>();
        int start = 0;

        while (start < text.length()) {
            int end = Math.min(start + chunkSize, text.length());

            if (end < text.length()) {
                // Find nearest separator
                int lastSepIndex = -1;
                for (String sep : separators) {
                    if (sep.isEmpty()) continue;
                    int idx = text.lastIndexOf(sep, end);
                    if (idx > start) {
                        lastSepIndex = idx + sep.length();
                        break;
                    }
                }
                if (lastSepIndex > start) {
                    end = lastSepIndex;
                }
            }

            String chunk = text.substring(start, end).trim();
            if (!chunk.isEmpty()) {
                chunks.add(chunk);
            }

            if (end >= text.length()) {
                break;
            }

            start = Math.max(start + 1, end - chunkOverlap);
        }

        return chunks;
    }
}
