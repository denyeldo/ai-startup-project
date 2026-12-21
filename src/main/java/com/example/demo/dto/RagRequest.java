package com.example.demo.dto;

import com.example.demo.enums.AiProvider;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

public record RagRequest(

        @NotBlank
        @Size(max = 4000)
        String question,

        @Min(1)
        @Max(10)
        int topK,

        @DecimalMin("0.0")
        @DecimalMax("1.0")
        double minSimilarity,

        @NotNull
        AiProvider provider,

        @Valid
        MetadataFilter filters

) {

        public RagRequest(
                String question,
                int topK,
                double minSimilarity,
                AiProvider provider) {

                this(
                        question,
                        topK,
                        minSimilarity,
                        provider,
                        null
                );
        }
}