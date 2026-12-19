package com.example.demo.dto;

public record SimilarityResult(
        String text1,
        String text2,
        double similarity
) {
}