package com.example.demo.dto;

public record SearchResult(
        String id,
        String text,
        String category,
        double similarity
) {
}