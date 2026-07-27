package io.nova.rag.embedding;

/**
 * Lightweight, deterministic hashing EmbeddingModel for testing and standalone demonstration.
 */
public class SimpleEmbeddingModel implements EmbeddingModel {

    private final int dimension;

    public SimpleEmbeddingModel() {
        this(384);
    }

    public SimpleEmbeddingModel(int dimension) {
        this.dimension = dimension;
    }

    @Override
    public float[] embed(String text) {
        float[] vector = new float[dimension];
        if (text == null || text.isBlank()) {
            return vector;
        }

        String[] tokens = text.toLowerCase().split("\\W+");
        for (String token : tokens) {
            if (token.isEmpty()) continue;
            int hash = Math.abs(token.hashCode()) % dimension;
            vector[hash] += 1.0f;
        }

        // L2 Normalization
        double sumSq = 0.0;
        for (float val : vector) {
            sumSq += val * val;
        }
        if (sumSq > 0) {
            float norm = (float) Math.sqrt(sumSq);
            for (int i = 0; i < dimension; i++) {
                vector[i] /= norm;
            }
        }

        return vector;
    }
}
