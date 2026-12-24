package com.example.demo.repo;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class DocumentMasterRepository {

    private final JdbcTemplate jdbcTemplate;

    public DocumentMasterRepository(
            JdbcTemplate jdbcTemplate) {

        this.jdbcTemplate = jdbcTemplate;
    }

    public void ensureExists(
            String tenantId,
            String documentId) {

        String sql = """
                INSERT INTO document_master (
                    tenant_id,
                    document_id
                )
                VALUES (?, ?)
                ON CONFLICT DO NOTHING
                """;

        jdbcTemplate.update(
                sql,
                tenantId,
                documentId
        );
    }

    public void lockDocument(
            String tenantId,
            String documentId) {

        String sql = """
                SELECT document_id
                FROM document_master
                WHERE tenant_id = ?
                  AND document_id = ?
                FOR UPDATE
                """;

        jdbcTemplate.queryForObject(
                sql,
                String.class,
                tenantId,
                documentId
        );
    }
}