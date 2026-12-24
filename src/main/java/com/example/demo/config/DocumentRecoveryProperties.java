package com.example.demo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(
        prefix = "app.document.recovery"
)
public class DocumentRecoveryProperties {

    private int maxRetries = 3;

    private int processingTimeoutMinutes = 10;

    private long scanIntervalMs = 60000;

    public int getMaxRetries() {
        return maxRetries;
    }

    public void setMaxRetries(int maxRetries) {
        this.maxRetries = maxRetries;
    }

    public int getProcessingTimeoutMinutes() {
        return processingTimeoutMinutes;
    }

    public void setProcessingTimeoutMinutes(
            int processingTimeoutMinutes) {

        this.processingTimeoutMinutes =
                processingTimeoutMinutes;
    }

    public long getScanIntervalMs() {
        return scanIntervalMs;
    }

    public void setScanIntervalMs(
            long scanIntervalMs) {

        this.scanIntervalMs = scanIntervalMs;
    }
}