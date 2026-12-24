package com.example.demo.service;

import com.example.demo.config.DocumentRecoveryProperties;

import com.example.demo.dto.*;
import com.example.demo.enums.*;
import com.example.demo.exception.DocumentConflictException;

import com.example.demo.repo.DocumentRegistryRepository;
import com.example.demo.repo.DocumentAttemptRepository;

import com.example.demo.util.DocumentHashUtil;
import com.example.demo.util.DocumentIdUtil;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

@Service
public class DocumentIngestionService {

    private final DocumentReaderService readerService;

    private final DocumentChunkingService chunkingService;

    private final VectorStore vectorStore;

    private final DocumentRegistryRepository
            registryRepository;

    private final DocumentAttemptRepository
            attemptRepository;

    private final DocumentRecoveryProperties
            recoveryProperties;

    public DocumentIngestionService(
            DocumentReaderService readerService,
            DocumentChunkingService chunkingService,
            VectorStore vectorStore,
            DocumentRegistryRepository registryRepository,
            DocumentAttemptRepository attemptRepository,
            DocumentRecoveryProperties recoveryProperties) {

        this.readerService = readerService;
        this.chunkingService = chunkingService;
        this.vectorStore = vectorStore;
        this.registryRepository = registryRepository;
        this.attemptRepository = attemptRepository;
        this.recoveryProperties = recoveryProperties;
    }

    public DocumentIngestionResponse ingest(
            MultipartFile file,
            DocumentIngestionRequest request) {

        validateFile(file);

        String hash =
                DocumentHashUtil.calculateSha256(file);

        DocumentRegistry registry =
                createRegistry(file, request, hash);

        UUID attemptId = UUID.randomUUID();

        boolean registered =
                registryRepository.register(
                        registry,
                        attemptId,
                        recoveryProperties.getMaxRetries(),
                        recoveryProperties
                                .getProcessingTimeoutMinutes()
                );

        if (!registered) {

            return handleExistingDocument(
                    request,
                    hash
            );
        }

        return processDocument(
                file,
                registry,
                attemptId
        );
    }

    public DocumentIngestionResponse recover(
            MultipartFile file,
            DocumentRecoveryRequest request) {

        validateFile(file);

        DocumentRegistry registry =
                registryRepository.findByVersion(
                        request.tenantId(),
                        request.documentId(),
                        request.version()
                ).orElseThrow(
                        () -> new DocumentConflictException(
                                "Document version not found")
                );

        if (registry.ingestionStatus()
                != IngestionStatus.FAILED) {

            throw new DocumentConflictException(
                    "Only FAILED documents can be recovered");
        }

        if (registry.documentStatus()
                != DocumentStatus.DRAFT) {

            throw new DocumentConflictException(
                    "Only DRAFT documents can be recovered");
        }

        String hash =
                DocumentHashUtil.calculateSha256(file);

        if (!registry.contentHash().equals(hash)) {

            throw new DocumentConflictException(
                    "Recovery requires the original file");
        }

        UUID attemptId = UUID.randomUUID();

        boolean claimed =
                attemptRepository.claimRetry(
                        registry.id(),
                        attemptId,
                        recoveryProperties
                                .getProcessingTimeoutMinutes()
                );

        if (!claimed) {

            throw new DocumentConflictException(
                    "Recovery already claimed "
                            + "or retry limit exceeded");
        }

        return processDocument(
                file,
                registry,
                attemptId
        );
    }

    private DocumentIngestionResponse processDocument(
            MultipartFile file,
            DocumentRegistry registry,
            UUID attemptId) {

        try {

            List<Document> originalDocuments =
                    readerService.read(file);

            List<Document> chunks =
                    chunkingService.chunk(
                            originalDocuments);

            if (chunks.isEmpty()) {

                throw new IllegalArgumentException(
                        "No usable text found");
            }

            List<Document> enrichedDocuments =
                    new ArrayList<>();

            for (int i = 0; i < chunks.size(); i++) {

                enrichedDocuments.add(
                        enrichDocument(
                                chunks.get(i),
                                registry,
                                attemptId,
                                i,
                                chunks.size()
                        )
                );
            }

            vectorStore.add(enrichedDocuments);

            boolean completed =
                    attemptRepository.markCompleted(
                            registry.id(),
                            attemptId,
                            enrichedDocuments.size()
                    );

            if (!completed) {

                throw new DocumentConflictException(
                        "Ingestion attempt expired "
                                + "or ownership was lost");
            }

            return new DocumentIngestionResponse(
                    registry.id(),
                    registry.documentId(),
                    registry.filename(),
                    registry.tenantId(),
                    registry.version(),
                    enrichedDocuments.size(),
                    IngestionStatus.COMPLETED,
                    DocumentStatus.DRAFT,
                    false
            );

        } catch (RuntimeException exception) {

            try {

                attemptRepository.markFailed(
                        registry.id(),
                        attemptId,
                        exception.getClass()
                                .getSimpleName()
                );

            } catch (RuntimeException updateException) {

                exception.addSuppressed(
                        updateException);
            }

            throw exception;
        }
    }

    private Document enrichDocument(
            Document chunk,
            DocumentRegistry registry,
            UUID attemptId,
            int chunkIndex,
            int totalChunks) {

        String chunkKey = String.format(
                "%s:%s:%d",
                registry.id(),
                attemptId,
                chunkIndex
        );

        String chunkId =
                DocumentIdUtil.toUuid(chunkKey);

        Map<String, Object> metadata =
                new HashMap<>(chunk.getMetadata());

        metadata.put(
                "registryId",
                registry.id().toString());

        metadata.put(
                "attemptId",
                attemptId.toString());

        metadata.put(
                "documentId",
                registry.documentId());

        metadata.put(
                "tenantId",
                registry.tenantId());

        metadata.put(
                "category",
                registry.category());

        metadata.put(
                "country",
                registry.country());

        metadata.put(
                "department",
                registry.department());

        metadata.put(
                "classification",
                registry.classification());

        metadata.put(
                "version",
                registry.version());

        metadata.put("status", "DRAFT");

        metadata.put(
                "filename",
                registry.filename());

        metadata.put(
                "contentHash",
                registry.contentHash());

        metadata.put("chunkIndex", chunkIndex);

        metadata.put("totalChunks", totalChunks);

        metadata.put("chunkId", chunkId);

        return new Document(
                chunkId,
                chunk.getText(),
                metadata
        );
    }

    private DocumentRegistry createRegistry(
            MultipartFile file,
            DocumentIngestionRequest request,
            String hash) {

        DocumentMetadata metadata =
                request.metadata();

        return new DocumentRegistry(
                UUID.randomUUID(),
                metadata.tenantId(),
                request.documentId(),
                metadata.version(),
                file.getOriginalFilename(),
                request.category(),
                metadata.country(),
                metadata.department(),
                metadata.classification(),
                hash,
                IngestionStatus.PROCESSING,
                DocumentStatus.DRAFT,
                0,
                null,
                null,
                null
        );
    }

    private DocumentIngestionResponse
    handleExistingDocument(
            DocumentIngestionRequest request,
            String hash) {

        DocumentMetadata metadata =
                request.metadata();

        DocumentRegistry existing =
                registryRepository.findByVersion(
                        metadata.tenantId(),
                        request.documentId(),
                        metadata.version()
                ).orElseThrow();

        if (!existing.contentHash().equals(hash)) {

            throw new DocumentConflictException(
                    "Content changed. Submit a new version.");
        }

        if (!metadataMatches(existing, request)) {

            throw new DocumentConflictException(
                    "Metadata changed. Submit a new version.");
        }

        if (existing.ingestionStatus()
                == IngestionStatus.PROCESSING) {

            throw new DocumentConflictException(
                    "Ingestion is already processing");
        }

        if (existing.ingestionStatus()
                == IngestionStatus.FAILED) {

            throw new DocumentConflictException(
                    "Use the recovery endpoint");
        }

        return new DocumentIngestionResponse(
                existing.id(),
                existing.documentId(),
                existing.filename(),
                existing.tenantId(),
                existing.version(),
                existing.chunkCount(),
                existing.ingestionStatus(),
                existing.documentStatus(),
                true
        );
    }

    private boolean metadataMatches(
            DocumentRegistry existing,
            DocumentIngestionRequest request) {

        DocumentMetadata metadata =
                request.metadata();

        return Objects.equals(
                existing.category(),
                request.category())

                && Objects.equals(
                existing.country(),
                metadata.country())

                && Objects.equals(
                existing.department(),
                metadata.department())

                && Objects.equals(
                existing.classification(),
                metadata.classification());
    }

    private void validateFile(MultipartFile file) {

        if (file == null || file.isEmpty()) {

            throw new IllegalArgumentException(
                    "Uploaded file is empty");
        }

        String filename =
                file.getOriginalFilename();

        if (filename == null || filename.isBlank()) {

            throw new IllegalArgumentException(
                    "Filename is required");
        }

        String normalized =
                filename.toLowerCase(Locale.ROOT);

        if (!normalized.endsWith(".pdf")
                && !normalized.endsWith(".txt")
                && !normalized.endsWith(".docx")) {

            throw new IllegalArgumentException(
                    "Unsupported document format");
        }
    }
}