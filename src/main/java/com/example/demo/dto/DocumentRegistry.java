package com.example.demo.dto;

import com.example.demo.enums.DocumentStatus;
import com.example.demo.enums.IngestionStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record DocumentRegistry(

        UUID id,

        String tenantId,

        String documentId,

        int version,

        String filename,

        String category,

        String country,

        String department,

        String classification,

        String contentHash,

        IngestionStatus ingestionStatus,

        DocumentStatus documentStatus,

        int chunkCount,

        String errorMessage,

        OffsetDateTime createdAt,

        OffsetDateTime updatedAt

) {
}