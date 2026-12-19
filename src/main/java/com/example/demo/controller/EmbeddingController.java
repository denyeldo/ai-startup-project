package com.example.demo.controller;

import com.example.demo.dto.EmbeddingRequest;
import com.example.demo.dto.EmbeddingResult;
import com.example.demo.service.EmbeddingService;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;
import com.example.demo.dto.SimilarityRequest;
import com.example.demo.dto.SimilarityResult;

@RestController
@RequestMapping("/ai/embedding")
public class EmbeddingController {

    private final EmbeddingService embeddingService;

    public EmbeddingController(
            EmbeddingService embeddingService) {

        this.embeddingService = embeddingService;
    }

    @PostMapping("/generate")
    public EmbeddingResult generate(
            @Valid @RequestBody EmbeddingRequest request) {

        return embeddingService.generateEmbedding(
                request.text()
        );
    }

    @PostMapping("/compare")
    public SimilarityResult compare(
            @Valid @RequestBody SimilarityRequest request) {

        return embeddingService.compare(
                request.text1(),
                request.text2()
        );
    }
}