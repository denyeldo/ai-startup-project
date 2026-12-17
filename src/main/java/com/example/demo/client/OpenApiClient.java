package com.example.demo.client;

import com.example.demo.dto.PaymentRequest;
import com.example.demo.dto.PaymentResponse;
import com.fasterxml.jackson.core.JsonProcessingException;

import java.util.Map;

public interface OpenApiClient {

    public PaymentResponse requestOpenApiClient(PaymentRequest request) throws JsonProcessingException;
}
