package com.example.demo.dto;

import com.example.demo.enums.AiProvider;

import java.util.List;

public record RagResponse(

        String question,

        String answer,

        AiProvider provider,

        List<SearchResult> sources

) {
}