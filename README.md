# AI-Powered Banking Payment Investigation Service

![Java](https://img.shields.io/badge/Java-21-orange) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.0-brightgreen) ![Maven](https://img.shields.io/badge/Build-Maven-blue) ![Status](https://img.shields.io/badge/Status-Proof%20of%20Concept-yellow)

## Overview

A Spring Boot microservice that uses generative AI to assist with failed banking payment investigations. It combines the OpenAI Responses API with configuration-driven investigation rules to produce concise, structured payment analysis.

The objective is to demonstrate how LLMs can be integrated into enterprise banking applications while retaining deterministic control over approved investigation actions. This is a learning project and proof of concept intended for synthetic transaction data, not a production payment system.

## Key Features

- REST API for analysing failed payment transactions.
- AI-generated transaction summaries and plain-language failure explanations.
- Configuration-driven recommended actions and required investigation information.
- Strict JSON Schema requested through OpenAI Structured Outputs.
- Typed request and response DTOs using Java records.
- Type-safe YAML configuration using `@ConfigurationProperties`.
- Constructor dependency injection and an interface-based OpenAI client.
- Java HTTP client with connection and request timeouts, HTTP status checks and response completion checks.
- Manual investigation fallback for unrecognised failure codes.
- Prompt instructions to avoid inventing customer details, balances or transaction history, and to avoid unverified retries.

## Architecture

```mermaid
flowchart TD
    A[REST Client / Postman] --> B[PaymentController]
    B --> C[OpenApiClient interface]
    C --> D[OpenApiClientImpl]
    E[PaymentInvestigationConfig] --> D
    F[OpenAIConfig] --> D
    G[application.yaml] --> E
    G --> F
    D -->|Transaction JSON + instructions + schema| H[OpenAI Responses API]
    H -->|Structured output| D
    D --> I[Deserialize PaymentResponse]
    E --> J[Apply configured investigation lists]
    I --> J
    J --> B
    B --> K[JSON response]
```

### Design principles

| Pattern or principle | Application |
|---|---|
| Adapter pattern | `OpenApiClient` isolates the controller from provider-specific HTTP integration. |
| Configuration-driven design | Failure codes and investigation rules are maintained in YAML. |
| Dependency injection | Configuration and client dependencies are supplied through constructors. |
| Contract-driven integration | A strict JSON Schema defines the expected AI output. |
| Hybrid AI and deterministic rules | The model generates explanations; Java replaces the investigation lists with configured values. |
| Separation of concerns | REST endpoints, configuration, DTOs and external API integration have separate packages. |

### Request flow

1. The REST controller accepts a `PaymentRequest`.
2. The client looks up the error code in `PaymentInvestigationConfig`, using a manual-investigation fallback when no rule matches.
3. The client builds an OpenAI Responses API request containing the transaction, system instructions and JSON Schema.
4. The response is checked for a successful HTTP status and completed model execution.
5. The generated `output_text` is deserialized into `PaymentResponse` using Jackson.
6. Java creates a new response with the configured recommended actions and required information.
7. The controller returns the resulting JSON response.

The configured investigation lists are currently applied after the AI call; they are not included in the actual model input. The current implementation maps required information directly to `missingInformation`, rather than checking which fields are genuinely missing.

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 | Records, text blocks and HTTP client |
| Spring Boot 4.2.0 | Application framework |
| Spring MVC | REST API |
| OpenAI Responses API | Generative AI integration |
| JSON Schema | Structured Outputs contract |
| Jackson (`tools.jackson`) | JSON serialization and deserialization |
| YAML | Application configuration and investigation rules |
| Maven / Maven Wrapper | Build and dependency management |
| JUnit / Spring Boot Test | Application context smoke test |

## Project Structure

```text
src/main/
├── java/com/example/demo/
│   ├── DemoApplication.java
│   ├── ServletInitializer.java
│   ├── client/
│   │   ├── OpenApiClient.java
│   │   └── OpenApiClientImpl.java
│   ├── config/
│   │   ├── OpenAIConfig.java
│   │   └── PaymentInvestigationConfig.java
│   ├── controller/
│   │   └── PaymentController.java
│   └── dto/
│       ├── PaymentRequest.java
│       └── PaymentResponse.java
└── resources/
    └── application.yaml
```

## Getting Started

### Prerequisites

- JDK 21
- Maven or the included Maven Wrapper
- An OpenAI API project with billing and access to a model supporting Responses API Structured Outputs
- Postman or curl (optional)

### 1. Configure credentials securely

Before running or publishing the project, replace the literal API key in `src/main/resources/application.yaml` with an environment variable reference. Preserve the existing investigation rules when editing the file.

```yaml
spring:
  application:
    name: demo

server:
  port: 8080
  servlet:
    context-path: /demo

open-api-client:
  key: ${OPENAI_API_KEY}
  model: ${OPENAI_MODEL}
  url: https://api.openai.com/v1/responses
  timeout: 120
```

Set environment variables in your terminal or IntelliJ run configuration:

```bash
export OPENAI_API_KEY='your-new-api-key'
export OPENAI_MODEL='your-supported-model-id'
```

The archived configuration uses `gpt-6-luna`; verify the actual model ID and access in your API project before running. The timeout property is bound but the current HTTP request uses a hardcoded 120-second timeout.

### 2. Build and run

```bash
./mvnw clean package
./mvnw spring-boot:run
```

On Windows, use `mvnw.cmd` instead of `./mvnw`.

The application is configured for port `8080` with context path `/demo`. Check the startup log to confirm that the configuration has been applied.

## REST API

### Analyse a failed payment

```http
POST /demo/api/v1/payments/analyse
Content-Type: application/json
```

Example request:

```json
{
  "transactionId": "TXN12345",
  "amount": 5000,
  "currency": "SGD",
  "status": "FAILED",
  "errorCode": "INSUFFICIENT_FUNDS"
}
```

Example invocation:

```bash
curl -X POST http://localhost:8080/demo/api/v1/payments/analyse \
  -H 'Content-Type: application/json' \
  -d '{"transactionId":"TXN12345","amount":5000,"currency":"SGD","status":"FAILED","errorCode":"INSUFFICIENT_FUNDS"}'
```

Illustrative successful response (`200 OK`, assuming the configuration lookup succeeds):

```json
{
  "transactionId": "TXN12345",
  "summary": "Payment of SGD 5000 failed",
  "failureReason": "Insufficient available funds",
  "recommendedActions": [
    "Verify available account balance",
    "Check existing earmarked amounts",
    "Verify applicable transaction fees"
  ],
  "missingInformation": [
    "availableBalance",
    "earmarkedAmount",
    "transactionFees"
  ]
}
```

The summary and explanation may vary between AI calls. The investigation lists are taken from the configured rule when the key matches.

## Configuration-Driven Investigation Rules

Investigation rules are stored in `application.yaml` and bound to a `Map<String, FailureType>`. Use quoted bracket notation for map keys to preserve underscores and exact error codes during Spring Boot binding.

```yaml
payment-investigation:
  failure-types:
    "[INSUFFICIENT_FUNDS]":
      recommended-actions:
        - Verify available account balance
        - Check existing earmarked amounts
        - Verify applicable transaction fees
      required-information:
        - availableBalance
        - earmarkedAmount
        - transactionFees
    "[FX_BOOKING_TIMEOUT]":
      recommended-actions:
        - Verify FX booking status
        - Check downstream response
        - Confirm booking status before retry
      required-information:
        - fxQuoteId
        - fxBookingReference
        - fxBookingStatus
```

New failure types can be added without modifying Java business logic. Restart the application after configuration changes. Unknown codes return the configured-in-code fallback `Manual investigation required` and an empty required-information list, provided the AI call succeeds.

## AI Integration and Guardrails

The OpenAI client submits the transaction as JSON, separate system instructions, and a strict JSON Schema named `payment_investigation`. All five response fields are required and additional properties are disallowed. The request also sets `store: false` and `max_output_tokens: 2000`.

Prompt instructions distinguish supplied facts from possible causes, prohibit invented account details, and discourage retrying without verification. These instructions reduce risk but do not guarantee factual accuracy. The application does not execute payments, query real balances or initiate retries.

## Testing

```bash
./mvnw test
```

The repository contains a Spring Boot context-loading test and a standalone `AiDemo` example under test sources. The latter is not an automated JUnit integration test. Recommended additional tests include rule binding, unknown failure codes, malformed model output, timeout handling, HTTP errors and mocked AI responses.

## Security and Production Considerations

- Never commit API keys. Rotate any exposed key and remove secrets from source files, generated artifacts and Git history before publication.
- Use synthetic or appropriately anonymised payment data; do not send confidential banking or customer data to an external model without approval.
- `store: false` is not a guarantee of zero provider-side retention.
- Do not log credentials, full configuration objects or sensitive upstream response bodies.
- Validate AI-generated content before relying on it for operational decisions.

## Roadmap

The following are proposed enhancements, not implemented capabilities:

- Separate payment analysis service and prompt builder from the provider adapter.
- Request validation and global exception handling with standardised error responses.
- Configurable request timeout and Resilience4j circuit breaker, bounded retry and fault tolerance.
- Deterministic missing-information detection and transaction ID validation.
- Unit and integration tests with mocked OpenAI responses.
- Audit events, metrics, correlation IDs and observability.
- Retrieval-augmented generation (RAG) using approved investigation runbooks.
- Tool calling for authorised, read-only payment status lookups.
- Docker, CI/CD and secure cloud deployment.

## Author

Eldo Deny

Enterprise Java, Spring Boot, distributed systems and applied generative AI learning project.
