package com.example.demo.repo;

import com.example.demo.dto.MetadataFilter;
import com.example.demo.util.MetadataFilterUtil;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;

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
            double minSimilarity,
            MetadataFilter filters) {

        SearchRequest.Builder builder =
                SearchRequest.builder()
                        .query(query)
                        .topK(topK)
                        .similarityThreshold(minSimilarity);

        Filter.Expression expression =
                MetadataFilterUtil.build(filters);

        if (expression != null) {

            builder.filterExpression(expression);
        }

        return vectorStore.similaritySearch(
                builder.build()
        );
    }

    public List<Document> search(
            String query,
            int topK,
            double minSimilarity) {

        return search(
                query,
                topK,
                minSimilarity,
                null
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