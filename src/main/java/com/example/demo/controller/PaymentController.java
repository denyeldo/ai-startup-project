package com.example.demo.controller;


import com.example.demo.client.OpenApiClient;
import com.example.demo.dto.PaymentRequest;
import com.example.demo.dto.PaymentResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final OpenApiClient openApiClient;

    public PaymentController(OpenApiClient openApiClient) {
        this.openApiClient = openApiClient;
    }

    @PostMapping("/analyse")
    public ResponseEntity<PaymentResponse> analyse(
            @RequestBody PaymentRequest request) throws JsonProcessingException {

        PaymentResponse response = openApiClient.requestOpenApiClient(request);
        /*PaymentResponse response = new PaymentResponse(
                request.transactionId(),
                "Payment status: " + request.status(),
                null,null,null
        );*/

        return ResponseEntity.ok(response);
    }


}
