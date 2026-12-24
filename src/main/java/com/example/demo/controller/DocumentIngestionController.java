package com.example.demo.controller;

import com.example.demo.dto.DocumentIngestionRequest;
import com.example.demo.dto.DocumentIngestionResponse;

import com.example.demo.exception.DocumentConflictException;

import com.example.demo.service.DocumentIngestionService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/ai/documents")
public class DocumentIngestionController {

    private final DocumentIngestionService
            ingestionService;

    public DocumentIngestionController(
            DocumentIngestionService ingestionService) {

        this.ingestionService = ingestionService;
    }

    @PostMapping(
            value = "/ingest",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<?> ingest(

            @RequestPart("file")
            MultipartFile file,

            @Valid
            @RequestPart("request")
            DocumentIngestionRequest request) {

        try {

            DocumentIngestionResponse response =
                    ingestionService.ingest(
                            file,
                            request
                    );

            if (response.duplicate()) {

                return ResponseEntity.ok(response);
            }

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(response);

        } catch (DocumentConflictException exception) {

            return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body(Map.of(
                            "error",
                            exception.getMessage()
                    ));

        } catch (IllegalArgumentException exception) {

            return ResponseEntity
                    .badRequest()
                    .body(Map.of(
                            "error",
                            exception.getMessage()
                    ));
        }
    }
}