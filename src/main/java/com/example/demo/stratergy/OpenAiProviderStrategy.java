
package com.example.demo.stratergy;

import com.example.demo.enums.AiProvider;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

@Component
public class OpenAiProviderStrategy
        implements AiProviderStrategy {

    private final ChatClient chatClient;

    public OpenAiProviderStrategy(
            @Qualifier("openAiChatClient")
            ChatClient chatClient) {

        this.chatClient = chatClient;
    }

    @Override
    public AiProvider getProvider() {

        return AiProvider.OPENAI;
    }

    @Override
    public ChatClient getChatClient() {

        return chatClient;
    }
}
