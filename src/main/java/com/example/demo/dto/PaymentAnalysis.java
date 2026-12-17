package com.example.demo.dto;

public record PaymentAnalysis(
        String transactionId,
        String summary,
        String failureReason
) {}
