package com.example.demo.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record DocumentActivationRequest(

        @NotBlank
        String tenantId,

        @NotBlank
        String documentId,

        @Min(1)
        int version

) {
}