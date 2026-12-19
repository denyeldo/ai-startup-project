package com.example.demo.controller;

import com.example.demo.dto.RagRequest;
import com.example.demo.dto.RagResponse;
import com.example.demo.service.RagService;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/ai/rag")
public class RagController {

    private final RagService ragService;

    public RagController(RagService ragService) {

        this.ragService = ragService;
    }

    @PostMapping("/ask")
    public RagResponse ask(
            @Valid @RequestBody RagRequest request) {

        return ragService.ask(request);
    }
}