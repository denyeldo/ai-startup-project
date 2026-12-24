package com.example.demo.dto;

import java.util.UUID;

public record DocumentActivationResponse(

        UUID registryId,

        String tenantId,

        String documentId,

        int activatedVersion,

        Integer expiredVersion,

        int activatedChunkCount,

        boolean alreadyActive,

        String status

) {
}