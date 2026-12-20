package com.example.demo.service;

import com.example.demo.dto.DocumentRequest;
import com.example.demo.dto.SearchRequest;
import com.example.demo.dto.SearchResult;
import com.example.demo.repo.PgVectorRepository;
import com.example.demo.util.DocumentIdUtil;

import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class SemanticSearchService {

    private final PgVectorRepository vectorRepository;

    public SemanticSearchService(
            PgVectorRepository vectorRepository) {

        this.vectorRepository = vectorRepository;
    }

    public void ingest(DocumentRequest request) {

        String uuid = DocumentIdUtil.toUuid(
                request.id()
        );

        Map<String, Object> metadata = Map.of(
                "documentId", request.id(),
                "category", request.category()
        );

        Document document = new Document(
                uuid,
                request.text(),
                metadata
        );

        vectorRepository.save(document);
    }

    public List<SearchResult> search(
            SearchRequest request) {

        List<Document> documents =
                vectorRepository.search(
                        request.query(),
                        request.topK(),
                        request.minSimilarity()
                );

        return documents.stream()
                .map(document -> new SearchResult(
                        (String) document.getMetadata()
                                .get("documentId"),

                        document.getText(),

                        (String) document.getMetadata()
                                .get("category"),

                        document.getScore()
                ))
                .toList();
    }

    public void delete(String id) {

        String uuid = DocumentIdUtil.toUuid(id);

        vectorRepository.delete(uuid);
    }

    public int count() {

        return vectorRepository.count();
    }
}