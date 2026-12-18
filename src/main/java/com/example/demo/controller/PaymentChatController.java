package com.example.demo.controller;

import com.example.demo.dto.ChatRequest;
import com.example.demo.dto.ChatResult;
import com.example.demo.service.PaymentChatService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/ai")
public class PaymentChatController {

    private final PaymentChatService chatService;

    public PaymentChatController(
            PaymentChatService chatService) {

        this.chatService = chatService;
    }

    @PostMapping("/chat")
    public ChatResult chat(
            @RequestBody ChatRequest request) {

        return chatService.chat(request);
    }
}