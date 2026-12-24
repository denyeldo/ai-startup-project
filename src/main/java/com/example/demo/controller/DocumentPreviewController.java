package com.example.demo.controller;

import com.example.demo.service.DocumentChunkingService;
import com.example.demo.service.DocumentReaderService;

import org.springframework.ai.document.Document;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/ai/documents")
public class DocumentPreviewController {

    private final DocumentReaderService readerService;

    private final DocumentChunkingService chunkingService;

    public DocumentPreviewController(
            DocumentReaderService readerService,
            DocumentChunkingService chunkingService) {

        this.readerService = readerService;
        this.chunkingService = chunkingService;
    }

    @PostMapping(
            value = "/preview",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<?> preview(
            @RequestParam("file") MultipartFile file) {

        try {

            List<Document> documents =
                    readerService.read(file);

            List<Document> chunks =
                    chunkingService.chunk(documents);

            List<Map<String, Object>> chunkDetails =
                    chunks.stream()
                            .map(chunk -> Map.<String, Object>of(
                                    "id", chunk.getId(),
                                    "text", chunk.getText(),
                                    "metadata", chunk.getMetadata(),
                                    "characterCount",
                                    chunk.getText().length()
                            ))
                            .toList();

            return ResponseEntity.ok(
                    Map.of(
                            "filename",
                            file.getOriginalFilename(),
                            "originalDocumentCount",
                            documents.size(),
                            "chunkCount",
                            chunks.size(),
                            "chunks",
                            chunkDetails
                    )
            );

        } catch (IllegalArgumentException exception) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "error", exception.getMessage()
                    ));
        }
    }
}