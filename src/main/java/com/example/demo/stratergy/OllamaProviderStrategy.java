package com.example.demo.stratergy;

import com.example.demo.enums.AiProvider;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

@Component
public class OllamaProviderStrategy
        implements AiProviderStrategy {

    private final ChatClient chatClient;

    public OllamaProviderStrategy(
            @Qualifier("ollamaChatClient")
            ChatClient chatClient) {

        this.chatClient = chatClient;
    }

    @Override
    public AiProvider getProvider() {

        return AiProvider.OLLAMA;
    }

    @Override
    public ChatClient getChatClient() {

        return chatClient;
    }
}

