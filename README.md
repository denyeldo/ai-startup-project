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
          # Enable after integrating the observability Advisor:
          # stream-usage: true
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

Target enriched response (not the current Spring AI DTO; the verified response has three fields):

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

Manual acceptance scenarios: insufficient funds, FX booking timeout, unknown error code, malformed input, upstream timeout, structured output validation, transaction ID consistency and streaming completion. Endpoint registration and successful Spring AI synchronous and SSE execution have been confirmed in local tests. Automated coverage, native schema enforcement for Spring AI, and full business validation are not asserted here.

## Security and responsible AI

Use synthetic data only. Do not send real customer, account or payment information to an external model. Keep credentials outside source control, revoke previously exposed keys, restrict Actuator access and avoid logging secrets. AI recommendations are advisory and must not initiate payments or retries without deterministic checks and appropriate authorisation.

## Verified local test results

| Endpoint | Result | Evidence |
|---|---|---|
| `/ai/analyse` | HTTP 200, JSON | TXN12346, FX_BOOKING_TIMEOUT; correct transaction ID and failure reason |
| `/ai/stream` | HTTP 200, SSE | TXN12345, SGD 5,000, INSUFFICIENT_FUNDS; multiple data events and completed response |
| `/actuator/mappings` | Registered mappings retrieved | Local Actuator output |

Streaming Postman requests completed in 2.99 and 3.33 seconds (mean 3.16 seconds; not a load test or time-to-first-token measurement). The synchronous response contained three DTO fields; amount and currency were omitted from its summary. Recommended actions and missing information still require shared business-rule integration on that path.

### Actual synchronous test response

```json
{
  "transactionId": "TXN12346",
  "summary": "Transaction failed. The supplied information does not specify further details.",
  "failureReason": "FX booking timed out (FX_BOOKING_TIMEOUT)."
}
```

## Implementation status

| Capability | Status |
|---|---|
| Direct OpenAI API and JSON Schema | Implemented previously |
| Spring AI synchronous DTO conversion | Locally verified |
| Reactive SSE streaming | Locally verified |
| Actuator mappings | Locally verified |
| Custom observability Advisor | Design and sample code prepared; verification pending |
| Conversation memory and `/ai/chat` | Design and sample code prepared; verification pending |
| Shared persistent memory | Planned |
| Ollama, LangChain4j, RAG, MCP and agents | Planned |

## Day 3 extensions — implementation and verification pending

The following design and sample implementation have been covered in training. They are not claimed as committed or tested repository features.

### AI observability Advisor

- `AiObservabilityAdvisor` implements `CallAdvisor` and `StreamAdvisor` and is registered using `ChatClient.Builder.defaultAdvisors(...)`.
- Capture elapsed time, execution mode, correlation ID, terminal status and provider-reported token usage without logging prompts, responses or financial data.
- Keep request state local to each invocation or reactive subscription; use `Flux.defer()` and `doFinally()` to observe completion, errors and cancellation.
- Capture final available usage metadata rather than blindly summing cumulative streaming counts. Enable `spring.ai.openai.chat.options.stream-usage: true` where supported.
- Production extension: propagate existing trace context using Micrometer/OpenTelemetry; distinguish model success from DTO conversion and business-validation success.

### Conversation memory

Planned components: `ChatMemoryConfig`, `PaymentChatService`, `PaymentChatController`, `ChatRequest` and `ChatResult`.

```mermaid
flowchart LR
    A[PaymentChatController] --> B[PaymentChatService]
    B --> C[ChatClient]
    C --> D[Observability Advisor]
    D --> E[MessageChatMemoryAdvisor]
    E --> F[ChatModel]
    E <--> G[MessageWindowChatMemory]
    G <--> H[InMemoryChatMemoryRepository]
```

Use a 10-message window (user and assistant messages combined), with a conversation ID passed via `ChatMemory.CONVERSATION_ID`. The initial repository is JVM-local; shared JDBC/PostgreSQL storage is planned for multi-pod deployment. A message window is not a token budget.

Proposed endpoint (available only after implementing the new controller):

```bash
curl -X POST http://localhost:8080/demo/ai/chat \
  -H 'Content-Type: application/json' \
  -d '{"conversationId":"investigation-001","message":"Transaction TXN12345 for SGD 5000 failed with INSUFFICIENT_FUNDS."}'

curl -X POST http://localhost:8080/demo/ai/chat \
  -H 'Content-Type: application/json' \
  -d '{"conversationId":"investigation-001","message":"What was the transaction amount and why did it fail?"}'
```

Acceptance tests: same-ID follow-up retains context; different ID does not retrieve that context; restart clears in-memory history; Advisor logs metadata for synchronous and streaming calls, including errors and cancellation. Production requirements include authenticated conversation ownership, per-conversation concurrency coordination, retention policies, token budgets and live verification of historical financial information.

### Conversation isolation test

```bash
curl -X POST http://localhost:8080/demo/ai/chat \
  -H 'Content-Type: application/json' \
  -d '{"conversationId":"investigation-002","message":"What was the transaction amount and why did it fail?"}'
```

Expected: no access to the first conversation's transaction details. This is a functional isolation test, not proof of authorization. Production deployments must validate conversation ownership using the authenticated user identity and coordinate concurrent updates to the same conversation. Historical balances and booking status must be verified against live systems before any retry recommendation.

## Roadmap

- Shared AI provider interface and configuration-driven strategy selection.
- Native structured output and business-level validation for Spring AI.
- Complete and verify Advisors, correlation IDs, token usage monitoring and Chat Memory.
- Local LLMs with Ollama, LangChain4j comparison and provider abstraction.
- Persistent conversation memory and resilience.
- RAG with embeddings and PostgreSQL/pgvector.
- Tool calling, MCP and agentic investigation workflows with human approval.
- Automated tests, Docker deployment and CI/CD.

## Author

Deny Eldo — [GitHub](https://github.com/denyeldo)
