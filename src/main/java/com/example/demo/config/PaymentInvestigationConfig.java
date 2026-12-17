package com.example.demo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;
import java.util.Map;

@ConfigurationProperties(prefix = "payment-investigation")
public record PaymentInvestigationConfig(
        Map<String, FailureType> failureTypes
) {

    public record FailureType(
            List<String> recommendedActions,
            List<String> requiredInformation
    ) {}
}