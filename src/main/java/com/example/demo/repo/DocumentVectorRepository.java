package com.example.demo.repo;

import com.example.demo.enums.DocumentStatus;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public class DocumentVectorRepository {

    private final JdbcTemplate jdbcTemplate;

    public DocumentVectorRepository(
            JdbcTemplate jdbcTemplate) {

        this.jdbcTemplate = jdbcTemplate;
    }

    public int updateChunkStatus(
            UUID registryId,
            UUID attemptId,
            DocumentStatus currentStatus,
            DocumentStatus newStatus) {

        String sql = """
                UPDATE vector_store
                SET metadata = CAST(
                    jsonb_set(
                        CAST(metadata AS jsonb),
                        '{status}',
                        to_jsonb(CAST(? AS text)),
                        true
                    ) AS json
                )
                WHERE metadata->>'registryId' = ?
                  AND metadata->>'attemptId'
                      IS NOT DISTINCT FROM ?
                  AND metadata->>'status' = ?
                """;

        return jdbcTemplate.update(
                sql,
                newStatus.name(),
                registryId.toString(),
                attemptId == null
                        ? null
                        : attemptId.toString(),
                currentStatus.name()
        );
    }

    public long countChunks(
            UUID registryId,
            UUID attemptId) {

        String sql = """
                SELECT COUNT(*)
                FROM vector_store
                WHERE metadata->>'registryId' = ?
                  AND metadata->>'attemptId'
                      IS NOT DISTINCT FROM ?
                """;

        Long count = jdbcTemplate.queryForObject(
                sql,
                Long.class,
                registryId.toString(),
                attemptId == null
                        ? null
                        : attemptId.toString()
        );

        return count == null ? 0 : count;
    }

    public int deleteObsoleteDraftChunks() {

        String sql = """
                DELETE FROM vector_store v
                USING document_registry r
                WHERE v.metadata->>'registryId'
                      = CAST(r.id AS text)
                  AND v.metadata->>'status' = 'DRAFT'
                  AND v.metadata->>'attemptId' IS NOT NULL
                  AND (
                      v.metadata->>'attemptId'
                          IS DISTINCT FROM
                          CAST(r.attempt_id AS text)
                      OR r.ingestion_status = 'FAILED'
                  )
                """;

        return jdbcTemplate.update(sql);
    }
}