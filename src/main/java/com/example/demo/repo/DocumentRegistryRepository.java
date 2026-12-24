package com.example.demo.repo;

import com.example.demo.dto.DocumentRegistry;
import com.example.demo.enums.DocumentStatus;
import com.example.demo.enums.IngestionStatus;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
public class DocumentRegistryRepository {

    private final JdbcTemplate jdbcTemplate;

    public DocumentRegistryRepository(
            JdbcTemplate jdbcTemplate) {

        this.jdbcTemplate = jdbcTemplate;
    }

    private static final RowMapper<DocumentRegistry>
            ROW_MAPPER = (rs, rowNum) ->
            new DocumentRegistry(

                    rs.getObject("id", UUID.class),
                    rs.getString("tenant_id"),
                    rs.getString("document_id"),
                    rs.getInt("version"),
                    rs.getString("filename"),
                    rs.getString("category"),
                    rs.getString("country"),
                    rs.getString("department"),
                    rs.getString("classification"),
                    rs.getString("content_hash"),

                    IngestionStatus.valueOf(
                            rs.getString("ingestion_status")),

                    DocumentStatus.valueOf(
                            rs.getString("document_status")),

                    rs.getInt("chunk_count"),
                    rs.getString("error_message"),

                    rs.getObject(
                            "created_at",
                            OffsetDateTime.class),

                    rs.getObject(
                            "updated_at",
                            OffsetDateTime.class)
            );

    public boolean register(
            DocumentRegistry document,
            UUID attemptId,
            int maxRetries,
            int timeoutMinutes) {

        String sql = """
            INSERT INTO document_registry (
                id,
                tenant_id,
                document_id,
                version,
                filename,
                category,
                country,
                department,
                classification,
                content_hash,
                ingestion_status,
                document_status,
                chunk_count,
                attempt_id,
                retry_count,
                max_retries,
                processing_started_at,
                processing_deadline
            )
            VALUES (
                ?, ?, ?, ?, ?, ?, ?, ?, ?, ?,
                'PROCESSING', 'DRAFT', 0,
                ?, 0, ?,
                CURRENT_TIMESTAMP,
                CURRENT_TIMESTAMP
                    + (? * INTERVAL '1 minute')
            )
            ON CONFLICT (
                tenant_id,
                document_id,
                version
            )
            DO NOTHING
            """;

        return jdbcTemplate.update(
                sql,
                document.id(),
                document.tenantId(),
                document.documentId(),
                document.version(),
                document.filename(),
                document.category(),
                document.country(),
                document.department(),
                document.classification(),
                document.contentHash(),
                attemptId,
                maxRetries,
                timeoutMinutes
        ) == 1;
    }

    public Optional<DocumentRegistry> findByVersion(
            String tenantId,
            String documentId,
            int version) {

        String sql = """
                SELECT *
                FROM document_registry
                WHERE tenant_id = ?
                  AND document_id = ?
                  AND version = ?
                """;

        return jdbcTemplate.query(
                sql,
                ROW_MAPPER,
                tenantId,
                documentId,
                version
        ).stream().findFirst();
    }

    public void markCompleted(
            UUID registryId,
            int chunkCount) {

        String sql = """
                UPDATE document_registry
                SET ingestion_status = 'COMPLETED',
                    chunk_count = ?,
                    error_message = NULL,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                  AND ingestion_status = 'PROCESSING'
                """;

        int updated = jdbcTemplate.update(
                sql,
                chunkCount,
                registryId
        );

        if (updated != 1) {
            throw new IllegalStateException(
                    "Invalid ingestion state transition");
        }
    }

    public void markFailed(
            UUID registryId,
            String errorMessage) {

        String sql = """
                UPDATE document_registry
                SET ingestion_status = 'FAILED',
                    error_message = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                  AND ingestion_status = 'PROCESSING'
                """;

        jdbcTemplate.update(
                sql,
                errorMessage,
                registryId
        );
    }

    public Optional<DocumentRegistry> findActiveVersion(
            String tenantId,
            String documentId) {

        String sql = """
            SELECT *
            FROM document_registry
            WHERE tenant_id = ?
              AND document_id = ?
              AND document_status = 'ACTIVE'
            """;

        return jdbcTemplate.query(
                sql,
                ROW_MAPPER,
                tenantId,
                documentId
        ).stream().findFirst();
    }

    public void expireVersion(UUID registryId) {

        String sql = """
            UPDATE document_registry
            SET document_status = 'EXPIRED',
                updated_at = CURRENT_TIMESTAMP
            WHERE id = ?
              AND document_status = 'ACTIVE'
            """;

        int updated = jdbcTemplate.update(
                sql,
                registryId
        );

        if (updated != 1) {

            throw new IllegalStateException(
                    "Unable to expire active version");
        }
    }

    public void activateVersion(UUID registryId) {

        String sql = """
            UPDATE document_registry
            SET document_status = 'ACTIVE',
                updated_at = CURRENT_TIMESTAMP
            WHERE id = ?
              AND ingestion_status = 'COMPLETED'
              AND document_status = 'DRAFT'
            """;

        int updated = jdbcTemplate.update(
                sql,
                registryId
        );

        if (updated != 1) {

            throw new IllegalStateException(
                    "Unable to activate document version");
        }
    }
}