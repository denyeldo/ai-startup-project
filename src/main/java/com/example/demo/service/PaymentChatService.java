
package com.example.demo.service;

import com.example.demo.dto.ChatRequest;
import com.example.demo.dto.ChatResult;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class PaymentChatService {

    private final ChatClient chatClient;

    public PaymentChatService(
            @Qualifier("ollamaChatClient")
            ChatClient ollamaChatClient,
            ChatMemory chatMemory) {

        this.chatClient = ollamaChatClient.mutate()
                .defaultSystem("""
                        You are a banking payment
                        investigation assistant.

                        Use supplied transaction information
                        and conversation history.

                        Do not invent customer or account
                        information.

                        Distinguish facts from possible causes.

                        Do not recommend retries without
                        verification.

                        Never execute financial transactions.
                        """)
                .defaultAdvisors(
                        MessageChatMemoryAdvisor
                                .builder(chatMemory)
                                .build()
                )
                .build();
    }

    public ChatResult chat(ChatRequest request) {

        String conversationId =
                request.conversationId();

        if (conversationId == null ||
                conversationId.isBlank()) {

            conversationId =
                    UUID.randomUUID().toString();
        }

        final String id = conversationId;

        String response = chatClient.prompt()
                .user(request.message())
                .advisors(advisor -> advisor.param(
                        ChatMemory.CONVERSATION_ID,
                        id
                ))
                .call()
                .content();

        return new ChatResult(id, response);
    }
}
