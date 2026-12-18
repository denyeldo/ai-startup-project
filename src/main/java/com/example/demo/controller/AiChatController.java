
package com.example.demo.controller;

import com.example.demo.dto.PaymentAnalysis;
import com.example.demo.enums.AiProvider;
import com.example.demo.service.AiChatClient;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/ai")
public class AiChatController {

    private final AiChatClient aiChatClient;

    public AiChatController(AiChatClient aiChatClient) {

        this.aiChatClient = aiChatClient;
    }

    @PostMapping("/analyse")
    public PaymentAnalysis analyse(
            @RequestBody String input,
            @RequestHeader(
                    value = "X-AI-Provider",
                    required = false)
            AiProvider provider) {

        return aiChatClient.analyse(input, provider);
    }

    @PostMapping(
            value = "/stream",
            produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> analyseStream(
            @RequestBody String input,
            @RequestHeader(
                    value = "X-AI-Provider",
                    required = false)
            AiProvider provider) {

        return aiChatClient.analyseStream(input, provider);
    }
}
