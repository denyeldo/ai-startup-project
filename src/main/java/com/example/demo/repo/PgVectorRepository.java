package com.example.demo.repo;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class PgVectorRepository {

    private final VectorStore vectorStore;
    private final JdbcTemplate jdbcTemplate;

    public PgVectorRepository(
            VectorStore vectorStore,
            JdbcTemplate jdbcTemplate) {

        this.vectorStore = vectorStore;
        this.jdbcTemplate = jdbcTemplate;
    }

    public void save(Document document) {

        vectorStore.add(List.of(document));
    }

    public List<Document> search(
            String query,
            int topK,
            double minSimilarity) {

        SearchRequest searchRequest =
                SearchRequest.builder()
                        .query(query)
                        .topK(topK)
                        .similarityThreshold(minSimilarity)
                        .build();

        return vectorStore.similaritySearch(
                searchRequest
        );
    }

    public void delete(String id) {

        vectorStore.delete(List.of(id));
    }

    public int count() {

        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM public.vector_store",
                Long.class
        );

        return count == null
                ? 0
                : Math.toIntExact(count);
    }
}