# GenAI Banking Payment Investigation Microservice

A Java and Spring AI portfolio project exploring how generative AI can support banking payment investigations. The service explains synthetic payment failures through cloud and local LLMs, supports runtime provider selection, and demonstrates conversational memory and inference observability.

> Personal learning project using synthetic data. Not a production banking system; no payment execution or automated financial decisions.

## Key capabilities

- **Multi-provider LLM integration:** OpenAI GPT-5-mini and local Llama 3.2 via Ollama.
- **Dynamic model routing:** select a provider per request without restarting the application, using Strategy and Factory-style registry patterns.
- **Structured responses:** Spring AI DTO conversion and a separate direct OpenAI Responses API integration with strict JSON Schema.
- **Reactive streaming:** incremental responses using Reactor Flux and Server-Sent Events (SSE).
- **Conversation memory:** Ollama-backed conversational endpoint with a ten-message in-memory window.
- **AI observability:** custom synchronous and streaming Advisors for correlation IDs, latency, status and available token usage.
- **Configuration-driven investigation:** predefined actions and required information for payment failure codes on the direct API path.

## Technology stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Application | Spring Boot 3.5.8, Spring MVC |
| AI framework | Spring AI 1.1.0 |
| Cloud inference | OpenAI Chat Completions and Responses APIs |
| Local inference | Ollama, llama3.2:3b |
| Streaming | Project Reactor, SSE |
| Conversation memory | MessageWindowChatMemory, InMemoryChatMemoryRepository |
| Serialization | Jackson 2 |
| Build | Maven |
| Observability | Custom AI Advisor, SLF4J, Spring Boot Actuator |

## Architecture

```mermaid
flowchart TD
    R[REST client] --> C[AiChatController]
    C --> S[AiChatClient service]
    S --> F[AiProviderFactory]
    F --> O[OpenAiProviderStrategy]
    F --> L[OllamaProviderStrategy]
    O --> OC[OpenAI ChatClient]
    L --> LC[Ollama ChatClient]
    OC --> OM[OpenAiChatModel]
    LC --> LM[OllamaChatModel]
    OM --> CLOUD[OpenAI API]
    LM --> LOCAL[Local Ollama server]
    R --> M[PaymentChatController]
    M --> MS[PaymentChatService]
    MS --> MC[Ollama conversation ChatClient]
    MC --> LM
    MEM[In-memory chat history] <--> MC
    ADV[AiObservabilityAdvisor] -.-> OC
    ADV -.-> LC
    R --> P[PaymentController]
    P --> D[OpenApiClientImpl]
    RULES[YAML investigation rules] --> D
    D --> RESP[OpenAI Responses API]
```

### Design decisions

| Pattern | Implementation |
|---|---|
| Strategy | `AiProviderStrategy` and provider-specific implementations |
| Factory-style registry | `AiProviderFactory` selects existing Spring-managed strategies from an immutable map |
| Dependency injection | Constructor injection and named `ChatClient` beans with `@Qualifier` |
| Provider abstraction | Spring AI `ChatModel` and `ChatClient` |
| Advisor chain | Cross-cutting AI observability and conversational memory |

Provider selection is request-local; no mutable singleton field stores the active provider. Both models are configured explicitly at startup. The original direct Responses API endpoint remains independent of the Spring AI router.

## Project structure

```text
src/main/java/com/example/demo/
├── advisor/       # AiObservabilityAdvisor
├── client/        # Direct OpenAI HTTP integration
├── config/        # AI clients, chat memory, investigation rules
├── controller/    # Analysis, streaming and conversation APIs
├── dto/           # Request and response records
├── enums/         # AiProvider
├── factory/       # AiProviderFactory
├── service/       # Routing and conversational services
└── stratergy/     # Provider strategy implementations
src/main/resources/application.yaml
```

The `stratergy` spelling reflects the current source package; renaming it to `strategy` is a minor cleanup opportunity.

## Getting started

Prerequisites: JDK 21, Maven, Git, Ollama and a valid OpenAI API key. The current application initializes both providers, so a key is required even when selecting Ollama for a request.

```bash
git clone https://github.com/denyeldo/ai-startup-project.git
cd ai-startup-project
```

### 1. Start local inference

The source configuration defaults to port **11434**. To reproduce the custom port used in local training, start Ollama on **11435**:

```bash
OLLAMA_HOST=127.0.0.1:11435 ollama serve
```

In another terminal:

```bash
export OLLAMA_HOST=127.0.0.1:11435
ollama pull llama3.2:3b
curl http://localhost:11435/api/tags
```

### 2. Configure and run Spring Boot

Set `OPENAI_API_KEY` securely in your environment or IntelliJ run configuration; never commit it. On macOS zsh, you can enter it without displaying it:

```bash
read -s 'OPENAI_API_KEY?OpenAI API key: '
export OPENAI_API_KEY
printf '\n'
export OPENAI_MODEL=gpt-5-mini
export OLLAMA_BASE_URL=http://localhost:11435
export OLLAMA_MODEL=llama3.2:3b
mvn clean compile
mvn spring-boot:run
```

| Environment variable | Default / requirement |
|---|---|
| `OPENAI_API_KEY` | Required |
| `OPENAI_MODEL` | `gpt-5-mini` |
| `OLLAMA_BASE_URL` | `http://localhost:11434` |
| `OLLAMA_MODEL` | `llama3.2:3b` |

Select models supported by your installation and account. The YAML disables automatic chat model and ChatClient builder creation (`spring.ai.model.chat: none`, `spring.ai.chat.client.enabled: false`) because `AiClientConfig` constructs both explicitly. OpenAI temperature is 1.0 and Ollama temperature is 0.2. `app.ai.default-provider` defaults to `OLLAMA`.

## REST API

Base URL: `http://localhost:8080/demo`

| Method | Endpoint | Provider / response |
|---|---|---|
| POST | `/ai/analyse` | Dynamic / PaymentAnalysis JSON |
| POST | `/ai/stream` | Dynamic / SSE |
| POST | `/ai/chat` | Ollama / conversational JSON |
| POST | `/api/v1/payments/analyse` | Direct OpenAI / PaymentResponse JSON |
| GET | `/actuator/health` | Health |
| GET | `/actuator/info` | Application information |
| GET | `/actuator/mappings` | Registered endpoints |

### Dynamic provider selection

`X-AI-Provider: OPENAI` or `X-AI-Provider: OLLAMA` selects the strategy for analysis and streaming. Omitting the header uses the configured default. An invalid enum value is expected to produce HTTP 400.

```bash
PAYMENT='{"transactionId":"TXN12345","amount":5000,"currency":"SGD","status":"FAILED","errorCode":"INSUFFICIENT_FUNDS"}'

for provider in OLLAMA OPENAI; do
  curl -i -X POST http://localhost:8080/demo/ai/analyse \
    -H 'Content-Type: application/json' \
    -H "X-AI-Provider: $provider" \
    -d "$PAYMENT"
done
```

Illustrative response (actual wording varies):

```json
{
  "transactionId": "TXN12345",
  "summary": "The SGD 5000 payment failed with INSUFFICIENT_FUNDS.",
  "failureReason": "The reported error indicates insufficient funds."
}
```

### Streaming

```bash
curl -N -X POST http://localhost:8080/demo/ai/stream \
  -H 'Content-Type: application/json' \
  -H 'Accept: text/event-stream' \
  -H 'X-AI-Provider: OLLAMA' \
  -d "$PAYMENT"
```

Change the header to `OPENAI` to test cloud streaming. SSE fragments are not necessarily individual tokens or a validated JSON DTO.

### Conversational memory

```bash
curl -X POST http://localhost:8080/demo/ai/chat \
  -H 'Content-Type: application/json' \
  -d '{"conversationId":"investigation-001","message":"Transaction TXN12345 for SGD 5000 failed with INSUFFICIENT_FUNDS."}'

curl -X POST http://localhost:8080/demo/ai/chat \
  -H 'Content-Type: application/json' \
  -d '{"conversationId":"investigation-001","message":"What was the transaction amount?"}'
```

The endpoint returns `conversationId` and `response`. Reuse the ID for follow-up questions; omit it to generate a new ID. Memory is process-local, bounded to ten messages, and lost on restart. A conversation ID is not authorization.

### Direct OpenAI Responses API

```bash
curl -X POST http://localhost:8080/demo/api/v1/payments/analyse \
  -H 'Content-Type: application/json' \
  -d "$PAYMENT"
```

This path requests strict JSON Schema with five fields: `transactionId`, `summary`, `failureReason`, `recommendedActions`, `missingInformation`. Java replaces the action and information lists using configured rules. The Spring AI analysis path currently returns only the first three fields.

## Investigation rules

| Error code | Recommended checks | Required information |
|---|---|---|
| INSUFFICIENT_FUNDS | Balance, earmarks, fees | availableBalance, earmarkedAmount, transactionFees |
| FX_BOOKING_TIMEOUT | FX status, downstream response, verify before retry | fxQuoteId, fxBookingReference, fxBookingStatus |

Unknown errors use a manual-investigation fallback on the direct path. Required fields are currently returned as missing information without checking actual field presence. Shared deterministic validation and missing-field calculation remain future work.

## Observability and local measurements

The custom Advisor records correlation ID, execution mode, elapsed time, status and available input/output/total token usage. The routing service logs the selected provider. Model-call success does not guarantee successful DTO conversion or business validation.

Earlier local Ollama integration tests (before the dynamic-routing refactor) recorded:

| Metric | Request 1 | Request 2 |
|---|---:|---:|
| Input tokens | 292 | 98 |
| Output tokens | 133 | 103 |
| Total tokens | 425 | 201 |
| Advisor latency | 5.802 s | 2.546 s |
| Generation throughput | 44.12 tokens/s | 44.19 tokens/s |
| Ollama HTTP status | 200 | 200 |

The second request reused 23 prompt-prefix tokens. These are individual local measurements with different prompt lengths, not a comparative benchmark or concurrency test. Earlier OpenAI synchronous and SSE tests also succeeded; the current dual-provider configuration still requires regression testing.

## Testing and implementation status

```bash
mvn clean test
curl http://localhost:8080/demo/actuator/health
curl http://localhost:8080/demo/actuator/mappings
```

| Capability | Status |
|---|---|
| Direct Responses API and strict schema request | Implemented |
| Spring AI OpenAI sync and SSE | Verified in earlier local tests |
| Ollama sync and Advisor token monitoring | Verified before routing refactor |
| Dual ChatModel / ChatClient configuration | Implemented in current source; runtime verification pending |
| Strategy registry and per-request routing | Implemented; end-to-end verification pending |
| In-memory conversation endpoint | Implemented; regression verification pending |
| Persistent memory, RAG, tools and agents | Planned |

Manual regression scenarios: both providers without restart; default and invalid headers; both SSE paths; same/different conversation IDs; model unavailable; malformed input; transaction ID consistency; output quality and missing-field handling. No automated coverage or production load-test results are claimed.

## Security and limitations

- Use synthetic records only; never send real banking data to an unapproved model.
- Header-based provider selection is a development mechanism, not an authorization policy. Do not automatically fall back from private inference to cloud inference.
- Keep credentials out of Git; revoke any previously exposed keys. Restrict Actuator and Ollama network access.
- Prompt instructions and DTO conversion do not guarantee factual accuracy or prevent prompt injection. Validate outputs and business rules independently.
- Manual model construction does not automatically inherit all auto-configured retry and observation settings. Configure explicit timeouts, resilience and tracing before production use.
- The direct HTTP implementation currently uses a hardcoded 120-second request timeout despite exposing a YAML timeout property.
- Conversation memory is not shared across pods and lacks ownership enforcement. Production use requires authenticated isolation, retention controls and concurrency handling.

## Roadmap

1. Complete dual-provider regression tests and shared structured-output/business validation.
2. Embeddings and semantic similarity search; PostgreSQL/pgvector integration.
3. Retrieval-Augmented Generation (RAG) with banking knowledge documents, citations and evaluation.
4. Tool calling and Model Context Protocol (MCP) for read-only investigation tools.
5. Agentic investigation workflows with human approval and deterministic controls.
6. AWS Bedrock exploration, resilience, cost controls, tracing and containerized deployment.

## Author

Deny Eldo — Java backend and distributed systems engineering portfolio.
