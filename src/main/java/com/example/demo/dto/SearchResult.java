package com.example.demo.dto;

import java.util.Map;

public record SearchResult(

        String id,

        String text,

        String category,

        double similarity,

        Map<String, Object> metadata

) {

    public SearchResult(
            String id,
            String text,
            String category,
            double similarity) {

        this(
                id,
                text,
                category,
                similarity,
                Map.of()
        );
    }
}