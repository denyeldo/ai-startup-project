package com.example.demo.dto;

import com.example.demo.enums.DocumentStatus;
import com.example.demo.enums.IngestionStatus;

import java.util.UUID;

public record DocumentIngestionResponse(

        UUID registryId,

        String documentId,

        String filename,

        String tenantId,

        int version,

        int chunkCount,

        IngestionStatus ingestionStatus,

        DocumentStatus documentStatus,

        boolean duplicate

) {
}