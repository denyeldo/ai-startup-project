package com.example.demo.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

public record PgSearchRequest(

        @NotBlank
        @Size(max = 4000)
        String query,

        @Min(1)
        @Max(100)
        int topK,

        @DecimalMin("0.0")
        @DecimalMax("1.0")
        double minSimilarity,

        @Valid
        MetadataFilter filters

) {
}