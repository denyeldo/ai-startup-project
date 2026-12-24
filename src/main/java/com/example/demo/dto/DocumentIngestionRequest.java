package com.example.demo.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record DocumentIngestionRequest(

        @NotBlank
        String documentId,

        @NotBlank
        String category,

        @NotNull
        @Valid
        DocumentMetadata metadata

) {
}