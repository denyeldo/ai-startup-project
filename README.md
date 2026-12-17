# GenAI Banking Payment Investigation Microservice

A personal portfolio project demonstrating how generative AI can augment payment investigation workflows using Java, Spring Boot and Spring AI. The service analyses synthetic failed payment records, explains reported errors and identifies investigation steps and missing information. It is an educational prototype, not a production banking system.

## Features

- Direct OpenAI Responses API integration using Java HTTP Client.
- Spring AI ChatClient integration with synchronous DTO conversion and reactive streaming using Project Reactor.
- JSON Schema-based structured output in the direct API implementation; DTO-based output conversion in Spring AI.
- Configuration-driven investigation rules for insufficient funds and FX booking timeouts.
- Prompt guardrails to distinguish facts from possible causes, avoid invented account details and discourage unverified retries.
- Environment-based API credentials and Spring Boot Actuator health and mapping endpoints.

## Technology stack

| Component | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.5.8 |
| AI framework | Spring AI 1.1.0 |
| LLM integration | OpenAI Responses API and Chat Completions API |
| HTTP | Java HTTP Client, Spring MVC |
| Streaming | Reactor Flux, Server-Sent Events (SSE) |
| JSON | Jackson 2 |
| Build | Maven |
| Monitoring | Spring Boot Actuator |

## Architecture

```mermaid
flowchart TD
    A[REST client] --> B[PaymentController]
    A --> C[AiChatController]
    B --> D[Direct HTTP integration]
    D --> E[OpenAI Responses API]
    C --> F[Spring AI ChatClient]
    F --> G[OpenAI Chat Completions API]
    H[Configured investigation rules] -.-> D
    E --> I[Structured analysis]
    G --> J[PaymentAnalysis DTO or SSE stream]
```

The two integration paths demonstrate direct API integration and framework-based abstraction. Consolidating them behind a common provider interface and shared business validation is a planned improvement.

## Getting started

Prerequisites: JDK 21, Maven, Git and an OpenAI API key with access to a compatible model.

```bash
git clone https://github.com/denyeldo/ai-startup-project.git
cd ai-startup-project
export OPENAI_API_KEY='your-api-key'
export OPENAI_MODEL='gpt-5-mini'
mvn clean package
mvn spring-boot:run
```

The model above is an example; select a model available to your account that supports the API and requested output format. In IntelliJ, configure the same environment variables in the run configuration. Never commit real credentials.

### Configuration

Merge the following settings into `src/main/resources/application.yml`, retaining the existing investigation rules:

```yaml
spring:
  application:
    name: demo
  ai:
    openai:
      api-key: ${OPENAI_API_KEY}
      chat:
        options:
          model: ${OPENAI_MODEL}
          temperature: 1.0
server:
  port: 8080
  servlet:
    context-path: /demo
open-api-client:
  key: ${OPENAI_API_KEY}
  model: ${OPENAI_MODEL}
  url: https://api.openai.com/v1/responses
  timeout: 120
app:
  ai:
    provider: spring-ai
management:
  endpoints:
    web:
      exposure:
        include: health,info,mappings
```

Some models reject non-default temperature values. The value `1.0` addresses the observed HTTP 400 error caused by Spring AI's default `0.7`. Provider selection through a shared strategy is planned; the property alone does not establish that routing is implemented.

## REST APIs

Base URL: `http://localhost:8080/demo`

| Method | Path (relative to base URL) | Purpose |
|---|---|---|
| POST | `/api/v1/payments/analyse` | Direct payment investigation |
| POST | `/ai/analyse` | Spring AI DTO-based analysis |
| POST | `/ai/stream` | Spring AI SSE streaming |
| GET | `/actuator/health` | Health check |
| GET | `/actuator/info` | Application information |
| GET | `/actuator/mappings` | Registered request mappings |

### 1. Direct payment investigation

```bash
curl -X POST http://localhost:8080/demo/api/v1/payments/analyse \
  -H 'Content-Type: application/json' \
  -d '{"transactionId":"TXN12345","amount":5000,"currency":"SGD","status":"FAILED","errorCode":"INSUFFICIENT_FUNDS"}'
```

### 2. Spring AI structured analysis

```bash
curl -X POST http://localhost:8080/demo/ai/analyse \
  -H 'Content-Type: application/json' \
  -d '{"transactionId":"TXN12345","amount":5000,"currency":"SGD","status":"FAILED","errorCode":"INSUFFICIENT_FUNDS"}'
```

Illustrative response (actual wording and DTO fields depend on the implementation):

```json
{
  "transactionId": "TXN12345",
  "summary": "A payment of SGD 5000 failed with INSUFFICIENT_FUNDS.",
  "failureReason": "The reported error indicates insufficient available funds.",
  "recommendedActions": [
    "Verify available account balance",
    "Check existing earmarked amounts",
    "Verify applicable transaction fees"
  ],
  "missingInformation": ["availableBalance", "earmarkedAmount", "transactionFees"]
}
```

### 3. Spring AI streaming

```bash
curl -N -X POST http://localhost:8080/demo/ai/stream \
  -H 'Content-Type: application/json' \
  -H 'Accept: text/event-stream' \
  -d '{"transactionId":"TXN12345","amount":5000,"currency":"SGD","status":"FAILED","errorCode":"INSUFFICIENT_FUNDS"}'
```

The `-N` flag disables curl buffering. Streaming returns incremental content, not a validated structured DTO.

### 4. Operational checks

```bash
curl http://localhost:8080/demo/actuator/health
curl http://localhost:8080/demo/actuator/info
curl -s http://localhost:8080/demo/actuator/mappings | jq -r '.contexts[].mappings.dispatcherServlets[][] | select(.handler | contains("com.example.demo")) | .predicate'
```

## Investigation rules

| Error code | Investigation steps | Required information |
|---|---|---|
| INSUFFICIENT_FUNDS | Verify balance, earmarks and fees | availableBalance, earmarkedAmount, transactionFees |
| FX_BOOKING_TIMEOUT | Verify booking status and downstream response before retry | fxQuoteId, fxBookingReference, fxBookingStatus |

Required information is not necessarily missing information. A production implementation should calculate missing fields from actual input and enforce approved actions in deterministic Java logic rather than relying on the LLM.

## Testing and validation

```bash
mvn clean test
```

Manual acceptance scenarios: insufficient funds, FX booking timeout, unknown error code, malformed input, upstream timeout, structured output validation, transaction ID consistency and streaming completion. Endpoint registration has been confirmed in local logs; successful execution after the temperature correction still needs verification. Automated coverage is not asserted here.

## Security and responsible AI

Use synthetic data only. Do not send real customer, account or payment information to an external model. Keep credentials outside source control, revoke previously exposed keys, restrict Actuator access and avoid logging secrets. AI recommendations are advisory and must not initiate payments or retries without deterministic checks and appropriate authorisation.

## Roadmap

- Shared AI provider interface and configuration-driven strategy selection.
- Native structured output and business-level validation for Spring AI.
- Advisors, correlation IDs, token usage monitoring and resilience.
- RAG with embeddings and PostgreSQL/pgvector.
- Tool calling, MCP and agentic investigation workflows with human approval.
- Automated tests, Docker deployment and CI/CD.

## Author

Deny Eldo — [GitHub](https://github.com/denyeldo)
