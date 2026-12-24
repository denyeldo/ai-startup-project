package com.example.demo.controller;

import com.example.demo.dto.DocumentRecoveryRequest;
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
public class DocumentRecoveryController {

    private final DocumentIngestionService
            ingestionService;

    public DocumentRecoveryController(
            DocumentIngestionService ingestionService) {

        this.ingestionService = ingestionService;
    }

    @PostMapping(
            value = "/recover",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<?> recover(

            @RequestPart("file")
            MultipartFile file,

            @Valid
            @RequestPart("request")
            DocumentRecoveryRequest request) {

        try {

            DocumentIngestionResponse response =
                    ingestionService.recover(
                            file,
                            request
                    );

            return ResponseEntity.ok(response);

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