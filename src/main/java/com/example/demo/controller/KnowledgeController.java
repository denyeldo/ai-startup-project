package com.example.demo.controller;

import com.example.demo.dto.DocumentRequest;
import com.example.demo.dto.SearchRequest;
import com.example.demo.dto.SearchResult;
import com.example.demo.service.InMemorySemanticSearchService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/ai/knowledge")
public class KnowledgeController {

    private final InMemorySemanticSearchService searchService;

    public KnowledgeController(
            InMemorySemanticSearchService searchService) {
        this.searchService = searchService;
    }

    @PostMapping("/documents")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void ingest(
            @Valid @RequestBody DocumentRequest request) {

        searchService.ingest(request);
    }

    @PostMapping("/search")
    public List<SearchResult> search(
            @Valid @RequestBody SearchRequest request) {

        return searchService.search(request);
    }

    @GetMapping("/count")
    public Map<String, Integer> count() {

        return Map.of("count", searchService.count());
    }

    @DeleteMapping("/documents/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {

        searchService.delete(id);
    }
}