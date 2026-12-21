package com.example.demo.controller;

import com.example.demo.dto.PgDocumentRequest;
import com.example.demo.dto.PgSearchRequest;
import com.example.demo.dto.RagRequest;
import com.example.demo.dto.SearchResult;

import com.example.demo.service.SemanticSearchService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/aip/knowledge")
public class PgVectorKnowledgeController {

    private final SemanticSearchService searchService;

    public PgVectorKnowledgeController(
            SemanticSearchService searchService) {

        this.searchService = searchService;
    }

    @PostMapping("/documents")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void ingest(
            @Valid @RequestBody PgDocumentRequest request) {

        searchService.ingest(request);
    }

    @PostMapping("/search")
    public List<SearchResult> search(
            @Valid @RequestBody PgSearchRequest request) {

        return searchService.search(request);
    }

    @GetMapping("/count")
    public Map<String, Integer> count() {

        return Map.of(
                "count",
                searchService.count()
        );
    }

    @DeleteMapping("/documents/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {

        searchService.delete(id);
    }

    @PostMapping("/ask")
    public List<SearchResult> ask(
            @Valid @RequestBody RagRequest request) {

        PgSearchRequest searchRequest =
                new PgSearchRequest(
                        request.question(),
                        request.topK(),
                        request.minSimilarity(),
                        request.filters()
                );

        return searchService.search(searchRequest);
    }
}