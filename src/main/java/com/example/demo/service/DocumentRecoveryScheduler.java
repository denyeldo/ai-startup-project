package com.example.demo.service;

import com.example.demo.repo.DocumentAttemptRepository;
import com.example.demo.repo.DocumentVectorRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class DocumentRecoveryScheduler {

    private static final Logger log =
            LoggerFactory.getLogger(
                    DocumentRecoveryScheduler.class);

    private final DocumentAttemptRepository
            attemptRepository;

    private final DocumentVectorRepository
            vectorRepository;

    public DocumentRecoveryScheduler(
            DocumentAttemptRepository attemptRepository,
            DocumentVectorRepository vectorRepository) {

        this.attemptRepository = attemptRepository;
        this.vectorRepository = vectorRepository;
    }

    @Scheduled(
            fixedDelayString =
                    "${app.document.recovery.scan-interval-ms:60000}"
    )
    public void recoverAbandonedDocuments() {

        int expired =
                attemptRepository
                        .expireAbandonedAttempts();

        if (expired > 0) {

            log.warn(
                    "Abandoned ingestion attempts expired: {}",
                    expired
            );
        }

        int deleted =
                vectorRepository
                        .deleteObsoleteDraftChunks();

        if (deleted > 0) {

            log.info(
                    "Obsolete draft chunks deleted: {}",
                    deleted
            );
        }
    }
}