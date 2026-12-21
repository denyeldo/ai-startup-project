package com.example.demo.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

public record MetadataFilter(

        String tenantId,

        String category,

        String country,

        String department,

        @Min(1)
        Integer version,

        @Pattern(regexp = "ACTIVE|EXPIRED|DRAFT")
        String status,

        String classification

) {
}