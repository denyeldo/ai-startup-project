package com.example.demo.dto;

import java.util.List;

public record PaymentResponse(
        String transactionId,
        String summary,
        String failureReason,
        List<String> recommendedActions,
        List<String> missingInformation
) {

    public PaymentResponse withRecommendedActions(
            List<String> actions,List<String> recommendedActions) {

        return new PaymentResponse(
                transactionId,
                summary,
                failureReason,
                actions,
                recommendedActions
        );
    }

}