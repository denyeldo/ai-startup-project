package com.example.demo.controller;

import com.example.demo.dto.DocumentActivationRequest;
import com.example.demo.dto.DocumentActivationResponse;

import com.example.demo.exception.DocumentConflictException;

import com.example.demo.service.DocumentActivationService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/ai/documents")
public class DocumentActivationController {

    private final DocumentActivationService
            activationService;

    public DocumentActivationController(
            DocumentActivationService activationService) {

        this.activationService = activationService;
    }

    @PostMapping("/activate")
    public ResponseEntity<?> activate(

            @Valid
            @RequestBody
            DocumentActivationRequest request) {

        try {

            DocumentActivationResponse response =
                    activationService.activate(request);

            return ResponseEntity.ok(response);

        } catch (DocumentConflictException exception) {

            return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body(Map.of(
                            "error",
                            exception.getMessage()
                    ));
        }
    }
}