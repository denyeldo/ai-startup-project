package com.example.demo.advisor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisor;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisorChain;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

@Component
public class AiObservabilityAdvisor
        implements CallAdvisor, StreamAdvisor {

    private static final Logger log =
            LoggerFactory.getLogger(AiObservabilityAdvisor.class);

    @Override
    public String getName() {
        return "AiObservabilityAdvisor";
    }

    @Override
    public int getOrder() {
        return 0;
    }

    @Override
    public ChatClientResponse adviseCall(
            ChatClientRequest request,
            CallAdvisorChain chain) {

        String correlationId = UUID.randomUUID().toString();
        long startTime = System.nanoTime();

        log.info("AI request started: correlationId={}, mode=SYNC",
                correlationId);

        try {

            ChatClientResponse response =
                    chain.nextCall(request);

            logUsage(correlationId, extractUsage(response));

            log.info(
                    "AI request completed: correlationId={}, " +
                            "mode=SYNC, durationMs={}, status=SUCCESS",
                    correlationId,
                    elapsedMillis(startTime));

            return response;

        } catch (RuntimeException ex) {

            log.error(
                    "AI request failed: correlationId={}, " +
                            "mode=SYNC, durationMs={}, errorType={}",
                    correlationId,
                    elapsedMillis(startTime),
                    ex.getClass().getSimpleName());

            throw ex;
        }
    }

    @Override
    public Flux<ChatClientResponse> adviseStream(
            ChatClientRequest request,
            StreamAdvisorChain chain) {

        return Flux.defer(() -> {

            String correlationId =
                    UUID.randomUUID().toString();

            long startTime = System.nanoTime();

            AtomicReference<Usage> latestUsage =
                    new AtomicReference<>();

            log.info(
                    "AI request started: correlationId={}, mode=STREAM",
                    correlationId);

            return Flux.defer(() -> chain.nextStream(request))

                    .doOnNext(response -> {

                        Usage usage = extractUsage(response);

                        if (usage != null &&
                                usage.getTotalTokens() != null &&
                                usage.getTotalTokens() > 0) {

                            latestUsage.set(usage);
                        }
                    })

                    .doOnError(ex -> log.error(
                            "AI stream error: correlationId={}, errorType={}",
                            correlationId,
                            ex.getClass().getSimpleName()))

                    .doFinally(signal -> {

                        logUsage(correlationId, latestUsage.get());

                        log.info(
                                "AI stream terminated: correlationId={}, " +
                                        "durationMs={}, signal={}",
                                correlationId,
                                elapsedMillis(startTime),
                                signal);
                    });
        });
    }

    private Usage extractUsage(ChatClientResponse response) {

        if (response == null ||
                response.chatResponse() == null ||
                response.chatResponse().getMetadata() == null) {

            return null;
        }

        return response.chatResponse()
                .getMetadata()
                .getUsage();
    }

    private void logUsage(String correlationId, Usage usage) {

        if (usage == null) {

            log.info(
                    "Token usage unavailable: correlationId={}",
                    correlationId);

            return;
        }

        log.info(
                "AI token usage: correlationId={}, " +
                        "inputTokens={}, outputTokens={}, totalTokens={}",
                correlationId,
                usage.getPromptTokens(),
                usage.getCompletionTokens(),
                usage.getTotalTokens());
    }

    private long elapsedMillis(long startTime) {

        return TimeUnit.NANOSECONDS.toMillis(
                System.nanoTime() - startTime);
    }
}