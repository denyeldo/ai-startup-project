package com.example.demo.controller;

import com.example.demo.dto.RagRequest;
import com.example.demo.dto.RagResponse;
import com.example.demo.service.AdvisorRagService;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/ai/rag/advisor")
public class AdvisorRagController {

    private final AdvisorRagService advisorRagService;

    public AdvisorRagController(
            AdvisorRagService advisorRagService) {

        this.advisorRagService = advisorRagService;
    }

    @PostMapping("/ask")
    public RagResponse ask(
            @Valid @RequestBody RagRequest request) {

        return advisorRagService.ask(request);
    }
}