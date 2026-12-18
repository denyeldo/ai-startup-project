
package com.example.demo.service;

import com.example.demo.dto.PaymentAnalysis;
import com.example.demo.enums.AiProvider;
import com.example.demo.factory.AiProviderFactory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import reactor.core.publisher.Flux;

@Service
public class AiChatClient {

    private static final Logger log =
            LoggerFactory.getLogger(AiChatClient.class);

    private final AiProviderFactory providerFactory;
    private final AiProvider defaultProvider;

    public AiChatClient(
            AiProviderFactory providerFactory,
            @Value("${app.ai.default-provider:OLLAMA}")
            AiProvider defaultProvider) {

        this.providerFactory = providerFactory;
        this.defaultProvider = defaultProvider;
    }

    public PaymentAnalysis analyse(
            String input,
            AiProvider provider) {

        AiProvider selectedProvider =
                resolveProvider(provider);

        log.info(
                "AI provider selected: {}, mode=SYNC",
                selectedProvider
        );

        return providerFactory
                .getStrategy(selectedProvider)
                .analyse(input);
    }

    public Flux<String> analyseStream(
            String input,
            AiProvider provider) {

        AiProvider selectedProvider =
                resolveProvider(provider);

        log.info(
                "AI provider selected: {}, mode=STREAM",
                selectedProvider
        );

        return providerFactory
                .getStrategy(selectedProvider)
                .analyseStream(input);
    }

    private AiProvider resolveProvider(
            AiProvider provider) {

        return provider != null
                ? provider
                : defaultProvider;
    }
}
