package com.example.demo.service;

import com.example.demo.dto.DocumentActivationRequest;
import com.example.demo.dto.DocumentActivationResponse;
import com.example.demo.dto.DocumentRegistry;

import com.example.demo.enums.DocumentStatus;
import com.example.demo.enums.IngestionStatus;

import com.example.demo.exception.DocumentConflictException;

import com.example.demo.repo.DocumentAttemptRepository;
import com.example.demo.repo.DocumentMasterRepository;
import com.example.demo.repo.DocumentRegistryRepository;
import com.example.demo.repo.DocumentVectorRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
public class DocumentActivationService {

    private final DocumentMasterRepository
            masterRepository;

    private final DocumentRegistryRepository
            registryRepository;

    private final DocumentVectorRepository
            vectorRepository;

    private final DocumentAttemptRepository attemptRepository;

    public DocumentActivationService(
            DocumentMasterRepository masterRepository,
            DocumentRegistryRepository registryRepository,
            DocumentVectorRepository vectorRepository, DocumentAttemptRepository attemptRepository) {

        this.masterRepository = masterRepository;
        this.registryRepository = registryRepository;
        this.vectorRepository = vectorRepository;
        this.attemptRepository = attemptRepository;
    }

    @Transactional
    public DocumentActivationResponse activate(
            DocumentActivationRequest request) {

        // Step 1: Ensure parent document exists

        masterRepository.ensureExists(
                request.tenantId(),
                request.documentId()
        );

        // Step 2: Acquire pessimistic lock

        masterRepository.lockDocument(
                request.tenantId(),
                request.documentId()
        );

        // Step 3: Retrieve target version

        DocumentRegistry target =
                registryRepository.findByVersion(
                        request.tenantId(),
                        request.documentId(),
                        request.version()
                ).orElseThrow(
                        () -> new DocumentConflictException(
                                "Document version not found")
                );

        // Step 4: Validate ingestion status

        if (target.ingestionStatus()
                != IngestionStatus.COMPLETED) {

            throw new DocumentConflictException(
                    "Document ingestion is not completed");
        }

        // Step 5: Handle duplicate activation

        if (target.documentStatus()
                == DocumentStatus.ACTIVE) {

            return new DocumentActivationResponse(
                    target.id(),
                    target.tenantId(),
                    target.documentId(),
                    target.version(),
                    null,
                    target.chunkCount(),
                    true,
                    "SUCCESS"
            );
        }

        // Step 6: Validate document status

        if (target.documentStatus()
                != DocumentStatus.DRAFT) {

            throw new DocumentConflictException(
                    "Only DRAFT documents can be activated");
        }

        // Step 7: Validate chunk completeness

        UUID targetAttemptId =
                attemptRepository.findAttemptId(target.id());

        long actualChunkCount =
                vectorRepository.countChunks(
                        target.id(),
                        targetAttemptId
                );

        if (actualChunkCount != target.chunkCount()
                || actualChunkCount == 0) {

            throw new IllegalStateException(
                    "Document chunk count mismatch");
        }

        // Step 8: Find existing active version

        Optional<DocumentRegistry> activeVersion =
                registryRepository.findActiveVersion(
                        request.tenantId(),
                        request.documentId()
                );

        Integer expiredVersion = null;

        if (activeVersion.isPresent()) {

            DocumentRegistry previous =
                    activeVersion.get();

            // Prevent activation of an older version

            if (target.version() <= previous.version()) {

                throw new DocumentConflictException(
                        "Cannot activate an older version");
            }

            // Step 9: Expire previous registry record

            registryRepository.expireVersion(
                    previous.id());

            // Step 10: Expire previous chunks

            UUID previousAttemptId =
                    attemptRepository.findAttemptId(previous.id());

            int expiredChunks =
                    vectorRepository.updateChunkStatus(
                            previous.id(),
                            previousAttemptId,
                            DocumentStatus.ACTIVE,
                            DocumentStatus.EXPIRED
                    );

            if (expiredChunks != previous.chunkCount()) {

                throw new IllegalStateException(
                        "Previous version chunk mismatch");
            }

            expiredVersion = previous.version();
        }

        // Step 11: Activate new registry record

        registryRepository.activateVersion(
                target.id());

        // Step 12: Activate new chunks

        int activatedChunks =
                vectorRepository.updateChunkStatus(
                        target.id(),
                        targetAttemptId,
                        DocumentStatus.DRAFT,
                        DocumentStatus.ACTIVE
                );

        if (activatedChunks != target.chunkCount()) {

            throw new IllegalStateException(
                    "Activated chunk count mismatch");
        }

        // Step 13: Return response

        return new DocumentActivationResponse(

                target.id(),

                target.tenantId(),

                target.documentId(),

                target.version(),

                expiredVersion,

                activatedChunks,

                false,

                "SUCCESS"
        );
    }
}