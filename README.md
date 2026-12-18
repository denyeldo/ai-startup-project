# GenAI Banking Payment Investigation Microservice

A Java-based GenAI backend portfolio project demonstrating how large language models can support banking payment investigations through structured responses, configuration-driven investigation rules, reactive streaming, custom AI observability and multi-turn conversation memory.

This is an educational prototype for synthetic payment data, not a production banking system. It does not execute financial transactions.

## Features

- Direct OpenAI Responses API integration using Java HttpClient and Jackson.
- Strict JSON Schema response format for direct API calls.
- Configuration-driven recommended investigation actions and required information, with a manual-investigation fallback for unknown error codes.
- Spring AI ChatClient integration with typed Java record responses.
- Server-Sent Events (SSE) streaming using Reactor Flux.
- Custom synchronous and streaming Advisors for invocation latency, correlation IDs, token usage and termination logging.
- Multi-turn conversations using MessageChatMemoryAdvisor and conversation IDs.
- Bounded in-memory conversation history of 10 messages.
- Spring Boot Actuator health, information and endpoint discovery.
- Environment-variable-based API credentials and model configuration.

## Technology stack

| Technology | Version / purpose |
|---|---|
| Java | 21 |
| Spring Boot | 3.5.8 |
| Spring AI | 1.1.0 |
| Maven | Build and dependency management |
| Spring MVC | REST endpoints |
| Project Reactor | Reactive response streaming |
| OpenAI | Responses API and Spring AI chat integration |
| Jackson | JSON serialization and deserialization |
| SLF4J | Application logging |
| Spring Boot Actuator | Operational endpoints |
| Chat Memory | In-memory repository; JDBC starter included for future persistence |

## Architecture

```mermaid
flowchart TD
    U[Operations user / API client] --> P[PaymentController]
    U --> A[AiChatController]
    U --> C[PaymentChatController]
    P --> D[OpenApiClientImpl]
    R[Configuration-driven failure rules] --> D
    D --> O[OpenAI Responses API]
    A --> S[AiChatClient]
    C --> T[PaymentChatService]
    S --> L[SimpleLoggerAdvisor and AiObservabilityAdvisor]
    T --> M[AiObservabilityAdvisor and MessageChatMemoryAdvisor]
    M <--> W[MessageWindowChatMemory]
    W <--> I[InMemoryChatMemoryRepository]
    L --> H[Spring AI ChatModel]
    M --> H
    H --> E[OpenAI Chat API]
```

The direct HTTP and Spring AI implementations are exposed through separate controllers. A shared provider strategy and configuration-based routing are future improvements; the existing `app.ai.provider` property does not currently switch implementations.

## Project structure

```text
src/main/java/com/example/demo/
├── advisor/
│   └── AiObservabilityAdvisor.java
├── client/
│   ├── OpenApiClient.java
│   └── OpenApiClientImpl.java
├── config/
│   ├── ChatMemoryConfig.java
│   ├── OpenAIConfig.java
│   └── PaymentInvestigationConfig.java
├── controller/
│   ├── AiChatController.java
│   ├── PaymentController.java
│   └── PaymentChatController.java
├── dto/
│   ├── ChatRequest.java
│   ├── ChatResult.java
│   ├── PaymentAnalysis.java
│   ├── PaymentRequest.java
│   └── PaymentResponse.java
└── service/
    ├── AiChatClient.java
    └── PaymentChatService.java
src/main/resources/application.yaml
pom.xml
```

## Getting started

Prerequisites: JDK 21, Maven and an OpenAI API key with access to a compatible model.

```bash
git clone https://github.com/denyeldo/ai-startup-project.git
cd ai-startup-project
export OPENAI_API_KEY='<your-api-key>'
export OPENAI_MODEL='gpt-5-mini'
mvn clean spring-boot:run
```

The model is an example; use a model available to your account that supports the required APIs and options. The application uses port 8080 and context path `/demo`.

**Current dependency caveat:** The POM includes the JDBC Chat Memory starter, but no datasource or database driver is configured. If startup fails with datasource auto-configuration errors, remove that starter until persistent memory is implemented. The current ChatMemoryConfig explicitly uses an in-memory repository.

### Configuration

Relevant settings in `application.yaml`:

```yaml
spring:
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
management:
  endpoints:
    web:
      exposure:
        include: health,info,mappings
```

The direct HTTP client currently uses a hardcoded 120-second request timeout and a 10-second connection timeout. Wiring the configured timeout into the client is a future improvement.

## REST APIs

Base URL: `http://localhost:8080/demo`

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/v1/payments/analyse` | Direct Responses API with strict schema and rule-based actions |
| POST | `/ai/analyse` | Spring AI typed payment analysis |
| POST | `/ai/stream` | Spring AI text streaming over SSE |
| POST | `/ai/chat` | Multi-turn payment investigation |
| GET | `/actuator/health` | Application health |
| GET | `/actuator/info` | Application information |
| GET | `/actuator/mappings` | Registered endpoint mappings |

### 1. Direct payment analysis

```bash
curl -X POST http://localhost:8080/demo/api/v1/payments/analyse \
  -H 'Content-Type: application/json' \
  -d '{"transactionId":"TXN12345","amount":5000,"currency":"SGD","status":"FAILED","errorCode":"INSUFFICIENT_FUNDS"}'
```

Illustrative response:

```json
{
  "transactionId": "TXN12345",
  "summary": "Payment of SGD 5000 failed.",
  "failureReason": "Insufficient funds.",
  "recommendedActions": [
    "Verify available account balance",
    "Check existing earmarked amounts",
    "Verify applicable transaction fees"
  ],
  "missingInformation": ["availableBalance", "earmarkedAmount", "transactionFees"]
}
```

The direct client replaces model-generated actions and missing-information fields with configured actions and required fields. The latter are not yet dynamically checked against available data.

### 2. Spring AI structured analysis

```bash
curl -X POST http://localhost:8080/demo/ai/analyse \
  -H 'Content-Type: application/json' \
  -d '{"transactionId":"TXN12346","amount":10000,"currency":"SGD","status":"FAILED","errorCode":"FX_BOOKING_TIMEOUT"}'
```

Response fields: `transactionId`, `summary`, `failureReason`. This endpoint uses `.entity(PaymentAnalysis.class)` for DTO conversion, not explicitly configured native JSON Schema enforcement.

### 3. Reactive streaming

```bash
curl -N -X POST http://localhost:8080/demo/ai/stream \
  -H 'Content-Type: application/json' \
  -H 'Accept: text/event-stream' \
  -d '{"transactionId":"TXN12345","amount":5000,"currency":"SGD","status":"FAILED","errorCode":"INSUFFICIENT_FUNDS"}'
```

The response uses `text/event-stream` and emits text fragments as they become available.

### 4. Multi-turn conversation

Start a conversation:

```bash
curl -X POST http://localhost:8080/demo/ai/chat \
  -H 'Content-Type: application/json' \
  -d '{"conversationId":"investigation-001","message":"Transaction TXN12345 for SGD 5000 failed with INSUFFICIENT_FUNDS."}'
```

Ask a follow-up using the same ID:

```bash
curl -X POST http://localhost:8080/demo/ai/chat \
  -H 'Content-Type: application/json' \
  -d '{"conversationId":"investigation-001","message":"What was the amount and why did it fail?"}'
```

Use a different conversation ID to test isolation. Omitting the ID generates a UUID, returned alongside the response. Memory is local to the JVM and is lost on restart. Conversation ownership authorization is not yet implemented.

## Configuration-driven investigation rules

| Failure code | Recommended checks | Required information |
|---|---|---|
| INSUFFICIENT_FUNDS | Available balance, earmarks, fees | availableBalance, earmarkedAmount, transactionFees |
| FX_BOOKING_TIMEOUT | Booking status, downstream response, verification before retry | fxQuoteId, fxBookingReference, fxBookingStatus |
| Unknown | Manual investigation | None configured |

The LLM provides the summary and explanation, while the direct API path supplies deterministic investigation recommendations from YAML. An FX timeout does not establish whether the downstream booking succeeded or failed.

## AI observability

`AiObservabilityAdvisor` implements both `CallAdvisor` and `StreamAdvisor`.

- Generates an invocation-specific UUID and measures elapsed time with `System.nanoTime()`.
- Logs synchronous success/failure and streaming terminal signals using `doFinally()`.
- Uses `Flux.defer()` and per-subscription state for streaming.
- Captures available token usage metadata rather than summing all chunks.
- Logs metadata without intentionally including full prompts or responses.

Streaming token usage is not explicitly enabled in the current YAML. Enable `spring.ai.openai.chat.options.stream-usage: true` if supported and verify the resulting metadata. Invocation IDs are not yet propagated distributed trace IDs. Advisor success does not establish successful downstream DTO conversion or business validation.

## Security and production limitations

- Use synthetic data only. Never commit API credentials.
- `SimpleLoggerAdvisor` is registered and DEBUG logging is enabled in the current source. Remove it or disable DEBUG before processing confidential data.
- Direct client exceptions can include provider response bodies; sanitize these before production logging.
- Prompt instructions are not security boundaries. Add authentication, authorization, input/output validation and data minimization.
- Validate returned transaction IDs against the request and independently verify current financial state before recommending retries.
- Add conversation ownership checks, retention policies and coordination for concurrent requests.
- Restrict Actuator endpoint exposure outside development.

## Implementation status and testing

| Capability | Status |
|---|---|
| Direct Responses API and schema | Implemented in source |
| Spring AI synchronous endpoint | Previously tested with HTTP 200 and JSON response |
| Spring AI SSE endpoint | Previously tested with HTTP 200 and multiple SSE events |
| Actuator mappings | Previously tested |
| Custom observability Advisor | Implemented; runtime verification pending |
| Multi-turn Chat Memory | Implemented; runtime verification pending |
| JDBC persistent memory | Dependency only; not configured |
| Automated integration and security tests | Coverage not established |

The latest source snapshot has not been rebuilt or executed as part of this review. Previous endpoint tests do not establish that the current snapshot starts successfully.

## Roadmap

- Verify Advisor logging, streaming usage and cancellation behavior.
- Verify conversation recall, isolation and restart behavior.
- Add persistent PostgreSQL conversation memory and concurrency controls.
- Introduce model provider abstraction, Ollama and local inference.
- Add embeddings, pgvector and retrieval-augmented generation (RAG).
- Add approved tool calling, Model Context Protocol (MCP) and agent workflows.
- Introduce distributed tracing, resilience, evaluation, automated tests and container deployment.

## Author

Deny Eldo — personal GenAI backend engineering portfolio project.
