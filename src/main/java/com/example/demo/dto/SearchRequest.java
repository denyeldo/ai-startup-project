package com.example.demo.dto;

import jakarta.validation.constraints.*;

public record SearchRequest(

        @NotBlank
        String query,

        @Min(1)
        @Max(100)
        int topK,

        @DecimalMin("-1.0")
        @DecimalMax("1.0")
        double minSimilarity

) {
}