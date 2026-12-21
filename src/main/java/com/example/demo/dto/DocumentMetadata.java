package com.example.demo.dto;

import jakarta.validation.constraints.*;

public record DocumentMetadata(

        @NotBlank
        String tenantId,

        @NotBlank
        String country,

        @NotBlank
        String department,

        @Min(1)
        int version,

        @NotBlank
        @Pattern(regexp = "ACTIVE|EXPIRED|DRAFT")
        String status,

        @NotBlank
        String classification

) {
}