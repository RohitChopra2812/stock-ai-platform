package com.stockai.stock_ai_platform.service;

import org.springframework.stereotype.Service;

@Service
public class EmbeddingService {

    private static final int EMBEDDING_DIM = 384;

    public float[] generateEmbedding(String text) {
        float[] embedding = new float[EMBEDDING_DIM];
        String normalized = text.toLowerCase().replaceAll("[^a-z0-9\\s]", "");
        String[] words = normalized.split("\\s+");

        for (String word : words) {
            if (word.isEmpty()) continue;
            int hash = Math.abs(word.hashCode());
            int index = hash % EMBEDDING_DIM;
            embedding[index] += 1.0f;

            if (word.length() > 2) {
                for (int i = 0; i < word.length() - 1; i++) {
                    String bigram = word.substring(i, i + 2);
                    int bigramHash = Math.abs(bigram.hashCode());
                    int bigramIndex = bigramHash % EMBEDDING_DIM;
                    embedding[bigramIndex] += 0.5f;
                }
            }
        }

        normalize(embedding);
        return embedding;
    }

    private void normalize(float[] vector) {
        float magnitude = 0.0f;
        for (float v : vector) {
            magnitude += v * v;
        }
        magnitude = (float) Math.sqrt(magnitude);
        if (magnitude > 0) {
            for (int i = 0; i < vector.length; i++) {
                vector[i] /= magnitude;
            }
        }
    }

    public String toPostgresVector(float[] embedding) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < embedding.length; i++) {
            sb.append(embedding[i]);
            if (i < embedding.length - 1) sb.append(",");
        }
        sb.append("]");
        return sb.toString();
    }
}