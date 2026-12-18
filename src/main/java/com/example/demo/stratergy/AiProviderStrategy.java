
package com.example.demo.stratergy;

import com.example.demo.enums.AiProvider;
import com.example.demo.dto.PaymentAnalysis;

import org.springframework.ai.chat.client.ChatClient;

import reactor.core.publisher.Flux;

public interface AiProviderStrategy {

    AiProvider getProvider();

    ChatClient getChatClient();

    default PaymentAnalysis analyse(String input) {

        return getChatClient()
                .prompt()
                .user(input)
                .call()
                .entity(PaymentAnalysis.class);
    }

    default Flux<String> analyseStream(String input) {

        return getChatClient()
                .prompt()
                .user(input)
                .stream()
                .content();
    }
}
