package com.example.demo.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record PgDocumentRequest(

        @NotBlank
        String id,

        @NotBlank
        String text,

        @NotBlank
        String category,

        @NotNull
        @Valid
        DocumentMetadata metadata

) {
}