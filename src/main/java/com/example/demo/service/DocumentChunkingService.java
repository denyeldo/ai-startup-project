package com.example.demo.service;

import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DocumentChunkingService {

    private final TokenTextSplitter tokenTextSplitter;

    public DocumentChunkingService(
            TokenTextSplitter tokenTextSplitter) {

        this.tokenTextSplitter = tokenTextSplitter;
    }

    public List<Document> chunk(
            List<Document> documents) {

        if (documents == null || documents.isEmpty()) {
            return List.of();
        }

        return tokenTextSplitter.apply(documents);
    }
}