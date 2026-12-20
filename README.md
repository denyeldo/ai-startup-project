# Enterprise Banking GenAI Assistant

A Java backend portfolio project demonstrating generative AI integration for synthetic banking payment investigation, semantic knowledge retrieval and retrieval-augmented generation (RAG). This is a learning prototype, not a production banking system.

## Technology stack

| Component | Technology |
|---|---|
| Backend | Java 21, Spring Boot 3.5.8, Maven |
| AI framework | Spring AI 1.1.0 |
| Chat models | OpenAI (gpt-5-mini), Ollama (llama3.2:3b) |
| Embeddings | Ollama nomic-embed-text, 768 dimensions |
| Persistent vector store | PostgreSQL, pgvector, HNSW, cosine distance |
| Database access | Spring JDBC, HikariCP |
| In-memory store | ConcurrentHashMap, Java cosine similarity |
| Monitoring | Spring Boot Actuator, custom AI observability advisor |

## Features

- Payment failure analysis through direct OpenAI Responses API and Spring AI ChatClient.
- Runtime chat provider selection using Strategy and Factory patterns.
- DTO-based structured responses and server-sent event streaming.
- YAML-driven payment investigation rules for insufficient funds and FX booking timeouts.
- Conversation memory using a ten-message in-memory window and Ollama.
- Embedding generation and cosine similarity comparison.
- Separate in-memory and PostgreSQL-backed knowledge APIs.
- Persistent semantic search using Spring AI VectorStore, HNSW and cosine distance.
- Manual RAG pipeline with retrieved document IDs, source metadata and configurable retrieval threshold.
- AI observability advisor and Actuator health, mappings and metrics.

## Architecture

```mermaid
flowchart TD
    A[REST clients] --> B[AiChatController]
    A --> C[PaymentController]
    A --> D[PaymentChatController]
    A --> E[KnowledgeController]
    A --> F[PgVectorKnowledgeController]
    A --> G[RagController]
    A --> H[EmbeddingController]
    B --> I[AiChatClient]
    I --> J[AiProviderFactory]
    J --> K[OpenAI strategy]
    J --> L[Ollama strategy]
    C --> M[Direct Responses API]
    D --> N[Ollama + in-memory chat history]
    E --> O[InMemorySemanticSearchService]
    O --> P[InMemoryVectorStore]
    F --> Q[SemanticSearchService]
    G --> R[RagService]
    R --> Q
    R --> J
    Q --> S[PgVectorRepository]
    S --> T[Spring AI VectorStore]
    T --> U[(PostgreSQL pgvector)]
    T --> V[Ollama embedding model]
    O --> V
    H --> V
```

### Source layout

```text
src/main/java/com/example/demo/
  advisor/      AI observability
  client/       Direct OpenAI API integration
  config/       Chat clients, memory and business rules
  controller/   REST endpoints
  dto/          Request and response records
  enums/        AI provider selection
  factory/      Provider strategy registry
  repo/         In-memory and pgvector repositories
  service/      Payment, embedding, search and RAG services
  stratergy/    OpenAI and Ollama strategies (current package spelling)
  util/         Cosine similarity and deterministic UUID conversion
src/main/resources/application.yaml
```

## Local setup

Prerequisites: JDK 21, Maven, Docker, Ollama, a valid OpenAI API key and optionally jq. Both chat providers are initialized at startup, so selecting Ollama as the default does not remove the OpenAI key requirement.

### 1. Start PostgreSQL with pgvector

```bash
docker volume create banking-ai-pgdata
docker run -d --name banking-ai-postgres \
  -e POSTGRES_DB=banking_ai \
  -e POSTGRES_USER=banking_user \
  -e POSTGRES_PASSWORD=banking_dev_password \
  -p 127.0.0.1:5432:5432 \
  -v banking-ai-pgdata:/var/lib/postgresql/data \
  pgvector/pgvector:pg16
```

For an existing container, use `docker start banking-ai-postgres` instead. The password above is a local-development example only. Existing volumes retain their original database credentials.

```bash
docker exec banking-ai-postgres pg_isready -U banking_user -d banking_ai
docker exec banking-ai-postgres psql -U banking_user -d banking_ai -c 'CREATE EXTENSION IF NOT EXISTS vector;'
```

### 2. Start Ollama on the configured custom port

In one terminal:

```bash
OLLAMA_HOST=127.0.0.1:11436 ollama serve
```

In another terminal:

```bash
export OLLAMA_HOST=127.0.0.1:11436
ollama pull llama3.2:3b
ollama pull nomic-embed-text
curl http://localhost:11436/api/tags
```

### 3. Configure environment variables

```bash
export OPENAI_API_KEY='your-valid-key'
export DB_PASSWORD='banking_dev_password'
export OLLAMA_BASE_URL='http://localhost:11436'
```

Use your actual credentials; never commit them. Set these variables in both IntelliJ application and Maven run configurations if running from the IDE.

| Variable | Default / requirement |
|---|---|
| OPENAI_API_KEY | Valid key required for current dual-provider startup |
| DB_PASSWORD | Actual database password |
| DB_URL | jdbc:postgresql://localhost:5432/banking_ai |
| DB_USERNAME | banking_user |
| OPENAI_MODEL | gpt-5-mini |
| OLLAMA_BASE_URL | http://localhost:11436 |
| OLLAMA_MODEL | llama3.2:3b |
| OLLAMA_EMBEDDING_MODEL | nomic-embed-text |
| AI_DEFAULT_PROVIDER | OLLAMA |
| SERVER_PORT | 8080 |

### 4. Build and run

```bash
mvn clean install
mvn spring-boot:run
```

The context-loading test requires the configured infrastructure and credentials. The application base URL is `http://localhost:8080/demo`.

```bash
export BASE=http://localhost:8080/demo
curl "$BASE/actuator/health"
```

## API reference

All paths below are relative to `/demo`.

| Method | Path | Purpose |
|---|---|---|
| POST | /api/v1/payments/analyse | Direct OpenAI payment analysis |
| POST | /ai/analyse | Spring AI payment analysis |
| POST | /ai/stream | SSE streaming |
| POST | /ai/chat | Ollama conversation memory |
| POST | /ai/embedding/generate | Generate embedding |
| POST | /ai/embedding/compare | Compare text similarity |
| POST | /ai/knowledge/documents | In-memory ingestion |
| POST | /ai/knowledge/search | In-memory search |
| GET | /ai/knowledge/count | In-memory count |
| DELETE | /ai/knowledge/documents/{id} | In-memory deletion |
| POST | /aip/knowledge/documents | PostgreSQL ingestion |
| POST | /aip/knowledge/search | PostgreSQL semantic search |
| GET | /aip/knowledge/count | PostgreSQL count |
| DELETE | /aip/knowledge/documents/{id} | PostgreSQL deletion |
| POST | /aip/knowledge/ask | Retrieval only, using RagRequest |
| POST | /ai/rag/ask | Full PostgreSQL-backed RAG |
| GET | /actuator/health | Health |
| GET | /actuator/info | Application information |
| GET | /actuator/mappings | Endpoint mappings |
| GET | /actuator/metrics | Available metrics |

### Payment analysis and streaming

```bash
PAYMENT='{"transactionId":"TXN12345","amount":5000,"currency":"SGD","status":"FAILED","errorCode":"INSUFFICIENT_FUNDS"}'
curl -s "$BASE/api/v1/payments/analyse" -H 'Content-Type: application/json' -d "$PAYMENT"
curl -s "$BASE/ai/analyse" -H 'Content-Type: application/json' -H 'X-AI-Provider: OLLAMA' -d "$PAYMENT"
curl -N "$BASE/ai/stream" -H 'Content-Type: application/json' -H 'Accept: text/event-stream' -H 'X-AI-Provider: OPENAI' -d "$PAYMENT"
```

The direct API returns transaction ID, summary, failure reason, recommended actions and missing information. The Spring AI analysis DTO contains transaction ID, summary and failure reason. The header accepts `OPENAI` or `OLLAMA`; omission uses the configured default.

### Chat memory

```bash
curl -s "$BASE/ai/chat" -H 'Content-Type: application/json' -d '{"conversationId":"demo-1","message":"Payment TXN12345 failed due to insufficient funds."}'
curl -s "$BASE/ai/chat" -H 'Content-Type: application/json' -d '{"conversationId":"demo-1","message":"What was the failure reason?"}'
```

Omit the conversation ID to generate one. Chat history is local to the application process and is not persisted in PostgreSQL.

### Embeddings

```bash
curl -s "$BASE/ai/embedding/generate" -H 'Content-Type: application/json' -d '{"text":"Insufficient funds"}'
curl -s "$BASE/ai/embedding/compare" -H 'Content-Type: application/json' -d '{"text1":"Insufficient funds","text2":"Customer does not have enough money"}'
```

### Ingest synthetic knowledge documents into PostgreSQL

```bash
while IFS= read -r doc; do
  curl -sS -f "$BASE/aip/knowledge/documents" -H 'Content-Type: application/json' -d "$doc"
done <<'JSONL'
{"id":"DOC001","category":"PAYMENTS","text":"For insufficient funds, verify available balance, earmarked amounts and transaction fees before considering retry."}
{"id":"DOC002","category":"FX","text":"For FX booking timeout, verify FX quote ID, booking reference and downstream booking status before retry."}
{"id":"DOC003","category":"PAYMENTS","text":"Identify duplicate payments using the idempotency key and retrieve the original transaction status."}
{"id":"DOC004","category":"ACCOUNT","text":"Verify earmark status and use the authorized compensation workflow to release reserved funds."}
{"id":"DOC005","category":"TECHNICAL","text":"Investigate downstream service health, circuit breakers, timeouts and message queue backlogs."}
{"id":"DOC006","category":"RECONCILIATION","text":"Compare payment records with downstream settlement records and investigate discrepancies."}
JSONL
curl -s "$BASE/aip/knowledge/count"
```

### Search and RAG

```bash
curl -s "$BASE/aip/knowledge/search" -H 'Content-Type: application/json' -d '{"query":"Customer does not have enough money","topK":3,"minSimilarity":0.3}'
RAG='{"question":"What should I investigate for insufficient funds?","topK":3,"minSimilarity":0.3,"provider":"OLLAMA"}'
curl -s "$BASE/aip/knowledge/ask" -H 'Content-Type: application/json' -d "$RAG"
curl -s "$BASE/ai/rag/ask" -H 'Content-Type: application/json' -d "$RAG"
```

Change `provider` to `OPENAI` to use cloud generation. Retrieval continues to use the same local embedding model. `/aip/knowledge/ask` returns search results only; `/ai/rag/ask` returns question, generated answer, provider and sources. If retrieval is empty, RAG returns an insufficient-knowledge message without calling the chat model.

### In-memory comparison and deletion

```bash
curl -s "$BASE/ai/knowledge/documents" -H 'Content-Type: application/json' -d '{"id":"MEM001","text":"Verify available balance","category":"PAYMENTS"}'
curl -s "$BASE/ai/knowledge/search" -H 'Content-Type: application/json' -d '{"query":"Insufficient funds","topK":3,"minSimilarity":0.3}'
curl -s "$BASE/ai/knowledge/count"
curl -X DELETE "$BASE/ai/knowledge/documents/MEM001"
curl -X DELETE "$BASE/aip/knowledge/documents/DOC006"
```

The two stores are independent. In-memory ingestion does not populate PostgreSQL or the RAG knowledge base.

## PostgreSQL implementation

`SemanticSearchService` maps business document IDs to deterministic UUIDs, stores original IDs and categories as metadata, and delegates ingestion/search/deletion to `PgVectorRepository`. The repository uses Spring AI VectorStore and JdbcTemplate for count. The configured table is `public.vector_store`, with 768-dimensional vectors and HNSW cosine indexing. Schema initialization is enabled for development; existing-table removal is disabled.

```sql
SELECT id, content, metadata, vector_dims(embedding) AS dimensions
FROM public.vector_store;
SELECT indexname, indexdef FROM pg_indexes WHERE tablename = 'vector_store';
```

Run SQL via `docker exec -it banking-ai-postgres psql -U banking_user -d banking_ai`. Restart the application and check `/aip/knowledge/count` to verify persistence. Re-ingest an existing ID and verify that only one row remains for that ID.

## Design considerations and known limitations

- Use the same embedding model and compatible configuration for ingestion and query. Changing the chat model does not require re-embedding; changing the embedding model generally does.
- Use thresholds between 0 and 1 for pgvector search. Current shared request DTOs allow negative values for the in-memory implementation; persistent retrieval should validate its own range.
- Category is stored as metadata, but metadata filtering is not yet implemented.
- Retrieved sources and prompt instructions do not guarantee factual grounding or valid citations. Post-generation validation is future work.
- Chat memory is process-local, not tenant-isolated or durable. No production authentication or authorization is demonstrated.
- The direct payment API uses configured investigation rules; required information should not be treated as verified missing data without checking supplied fields.
- Only synthetic or approved non-sensitive data should be sent to cloud models. The provider header is a prototype, not an authorization mechanism.
- Use managed secrets, restricted Actuator access, database migrations and tested connection pools for production. Automatic schema initialization is a development convenience.
- The count SQL is tied to the configured default table name. Keep it aligned if changing schema/table configuration.

## Roadmap

Metadata filtering and access control; document readers and chunking; hybrid search and reranking; RAG evaluation and citation validation; tool calling and MCP; agent workflows with human approval; resilience, security and deployment.

## Verification status

PostgreSQL/pgvector dependencies, configuration, repository, dedicated controller and RAG wiring are present in the reviewed source archive. The README reflects static source inspection; an independent build and runtime test were not performed during documentation generation.
