package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;

public record SimilarityRequest(
        @NotBlank String text1,
        @NotBlank String text2
) {
}