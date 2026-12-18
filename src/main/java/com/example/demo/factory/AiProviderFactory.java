
package com.example.demo.factory;

import com.example.demo.enums.AiProvider;
import com.example.demo.stratergy.AiProviderStrategy;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class AiProviderFactory {

    private final Map<AiProvider, AiProviderStrategy>
            strategies;

    public AiProviderFactory(
            List<AiProviderStrategy> providerStrategies) {

        this.strategies = providerStrategies.stream()
                .collect(Collectors.toUnmodifiableMap(
                        AiProviderStrategy::getProvider,
                        Function.identity()
                ));
    }

    public AiProviderStrategy getStrategy(
            AiProvider provider) {

        AiProviderStrategy strategy =
                strategies.get(provider);

        if (strategy == null) {

            throw new IllegalArgumentException(
                    "Unsupported AI provider: " + provider
            );
        }

        return strategy;
    }
}
