package com.example.demo.dto;

public record EmbeddingResult(
        String text,
        int dimensions,
        float[] embedding
) {
}