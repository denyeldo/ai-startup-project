package com.example.demo.dto;

import java.math.BigDecimal;

public record PaymentRequest(
        String transactionId,
        BigDecimal amount,
        String currency,
        String status,
        String errorCode
) {}
