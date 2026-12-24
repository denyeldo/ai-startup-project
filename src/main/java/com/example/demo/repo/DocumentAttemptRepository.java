package com.example.demo.repo;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public class DocumentAttemptRepository {

    private final JdbcTemplate jdbcTemplate;

    public DocumentAttemptRepository(
            JdbcTemplate jdbcTemplate) {

        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean claimRetry(
            UUID registryId,
            UUID attemptId,
            int timeoutMinutes) {

        String sql = """
                UPDATE document_registry
                SET ingestion_status = 'PROCESSING',
                    attempt_id = ?,
                    retry_count = retry_count + 1,
                    last_retry_at = CURRENT_TIMESTAMP,
                    processing_started_at = CURRENT_TIMESTAMP,
                    processing_deadline = CURRENT_TIMESTAMP
                        + (? * INTERVAL '1 minute'),
                    error_message = NULL,
                    chunk_count = 0,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                  AND ingestion_status = 'FAILED'
                  AND document_status = 'DRAFT'
                  AND retry_count < max_retries
                """;

        return jdbcTemplate.update(
                sql,
                attemptId,
                timeoutMinutes,
                registryId
        ) == 1;
    }

    public boolean markCompleted(
            UUID registryId,
            UUID attemptId,
            int chunkCount) {

        String sql = """
                UPDATE document_registry
                SET ingestion_status = 'COMPLETED',
                    chunk_count = ?,
                    error_message = NULL,
                    processing_deadline = NULL,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                  AND attempt_id = ?
                  AND ingestion_status = 'PROCESSING'
                  AND processing_deadline > CURRENT_TIMESTAMP
                """;

        return jdbcTemplate.update(
                sql,
                chunkCount,
                registryId,
                attemptId
        ) == 1;
    }

    public boolean markFailed(
            UUID registryId,
            UUID attemptId,
            String errorMessage) {

        String sql = """
                UPDATE document_registry
                SET ingestion_status = 'FAILED',
                    error_message = ?,
                    processing_deadline = NULL,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                  AND attempt_id = ?
                  AND ingestion_status = 'PROCESSING'
                """;

        return jdbcTemplate.update(
                sql,
                errorMessage,
                registryId,
                attemptId
        ) == 1;
    }

    public int expireAbandonedAttempts() {

        String sql = """
                UPDATE document_registry
                SET ingestion_status = 'FAILED',
                    error_message = 'PROCESSING_TIMEOUT',
                    processing_deadline = NULL,
                    updated_at = CURRENT_TIMESTAMP
                WHERE ingestion_status = 'PROCESSING'
                  AND processing_deadline <= CURRENT_TIMESTAMP
                """;

        return jdbcTemplate.update(sql);
    }

    public UUID findAttemptId(UUID registryId) {

        String sql = """
                SELECT attempt_id
                FROM document_registry
                WHERE id = ?
                """;

        return jdbcTemplate.queryForObject(
                sql,
                UUID.class,
                registryId
        );
    }
}