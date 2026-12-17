package com.example.demo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "open-api-client")
public record OpenAIConfig(
        String key,
        String model,
        String url,
        int timeout
) {}