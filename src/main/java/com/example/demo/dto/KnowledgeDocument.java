package com.example.demo.dto;

public record KnowledgeDocument(
        String id,
        String text,
        String category,
        float[] embedding
) {
    public KnowledgeDocument {
        embedding = embedding.clone();
    }

    @Override
    public float[] embedding() {
        return embedding.clone();
    }
}