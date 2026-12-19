package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;

public record DocumentRequest(
        @NotBlank String id,
        @NotBlank String text,
        @NotBlank String category
) {
}