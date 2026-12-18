package com.example.demo.service;

import com.example.demo.advisor.AiObservabilityAdvisor;
import com.example.demo.dto.ChatRequest;
import com.example.demo.dto.ChatResult;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class PaymentChatService {

    private final ChatClient chatClient;

    public PaymentChatService(
            ChatClient.Builder builder,
            ChatMemory chatMemory, AiObservabilityAdvisor advisor) {

        this.chatClient = builder.clone()
                .defaultSystem("""
                    You are a banking payment investigation assistant.

                    Use supplied transaction information and
                    conversation history for context.

                    Do not invent account or customer information.
                    Distinguish facts from possible causes.
                    Do not recommend retries without verification.
                    If information is missing, explicitly state it.
                    Never execute financial transactions.
                    """)
                .defaultAdvisors(advisor,
                        MessageChatMemoryAdvisor
                                .builder(chatMemory)
                                .build())
                .build();
    }

    public ChatResult chat(ChatRequest request) {

        String conversationId = request.conversationId();

        if (conversationId == null ||
                conversationId.isBlank()) {

            conversationId = UUID.randomUUID().toString();
        }

        final String id = conversationId;

        String response = chatClient.prompt()
                .user(request.message())
                .advisors(a -> a.param(
                        ChatMemory.CONVERSATION_ID, id))
                .call()
                .content();

        return new ChatResult(id, response);
    }
}