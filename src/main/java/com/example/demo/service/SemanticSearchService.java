package com.example.demo.service;

import com.example.demo.dto.DocumentMetadata;
import com.example.demo.dto.PgDocumentRequest;
import com.example.demo.dto.PgSearchRequest;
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

    public void ingest(PgDocumentRequest request) {

        String uuid = DocumentIdUtil.toUuid(
                request.id()
        );

        DocumentMetadata attributes =
                request.metadata();

        Map<String, Object> metadata = Map.of(
                "documentId", request.id(),
                "category", request.category(),
                "tenantId", attributes.tenantId(),
                "country", attributes.country(),
                "department", attributes.department(),
                "version", attributes.version(),
                "status", attributes.status(),
                "classification", attributes.classification()
        );

        Document document = new Document(
                uuid,
                request.text(),
                metadata
        );

        vectorRepository.save(document);
    }

    public List<SearchResult> search(
            PgSearchRequest request) {

        List<Document> documents =
                vectorRepository.search(
                        request.query(),
                        request.topK(),
                        request.minSimilarity(),
                        request.filters()
                );

        return documents.stream()
                .map(document -> new SearchResult(

                        (String) document.getMetadata()
                                .get("documentId"),

                        document.getText(),

                        (String) document.getMetadata()
                                .get("category"),

                        document.getScore(),

                        document.getMetadata()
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