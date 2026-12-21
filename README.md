# Enterprise Banking GenAI Assistant

A Java backend portfolio project demonstrating generative AI integration for synthetic banking payment investigation, semantic knowledge retrieval and retrieval-augmented generation (RAG). This is a learning prototype, not a production banking system.

**Current milestone:** Day 6.6 — Manual and advisor-based RAG with PostgreSQL metadata filtering.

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
- Dynamic metadata filtering with Spring AI FilterExpressionBuilder and database-side similarity search.
- Metadata-aware ingestion with tenant, country, department, category, version, status and classification.
- Manual RAG pipeline with ACTIVE-only retrieval, document IDs, source metadata and configurable retrieval threshold.
- Manual RAG empty retrieval short-circuit without a generative model call.
- Advisor-based RAG using QuestionAnswerAdvisor, automatic prompt augmentation and retrieved source extraction from ChatClientResponse context.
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
    A --> AR[AdvisorRagController]
    AR --> AS[AdvisorRagService]
    AS --> J
    AS --> QA[QuestionAnswerAdvisor]
    QA --> T
    AS --> W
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
    S --> W[MetadataFilterUtil]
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
  util/         Cosine similarity, deterministic UUIDs and metadata filter builder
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

### Troubleshooting

If Maven context tests fail with `Failed to obtain JDBC Connection` or SCRAM authentication reports no password, set `DB_PASSWORD` in the Maven runner as well as the application runner. The current YAML defaults an absent DB_PASSWORD to an empty string. Check Docker and database readiness before rebuilding. Do not skip tests as a permanent fix.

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
| POST | /aip/knowledge/documents | PostgreSQL ingestion with required metadata |
| POST | /aip/knowledge/search | PostgreSQL semantic search with optional filters |
| GET | /aip/knowledge/count | PostgreSQL count |
| DELETE | /aip/knowledge/documents/{id} | PostgreSQL deletion |
| POST | /aip/knowledge/ask | Retrieval only, using RagRequest |
| POST | /ai/rag/ask | Manual PostgreSQL-backed RAG, ACTIVE-only |
| POST | /ai/rag/advisor/ask | QuestionAnswerAdvisor RAG, ACTIVE-only |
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

`PgDocumentRequest` requires `id`, `text`, `category` and a nested `metadata` object. All six nested metadata fields are required; version must be at least 1 and status must be ACTIVE, EXPIRED or DRAFT. The original in-memory ingestion format is unchanged.

```bash
while IFS= read -r doc; do
  curl -sS -f "$BASE/aip/knowledge/documents" -H 'Content-Type: application/json' -d "$doc" || break
done <<'JSONL'
{"id":"DOC101","text":"Verify available balance, earmarked amounts and transaction fees before considering a retry.","category":"PAYMENTS","metadata":{"tenantId":"BANK001","country":"SG","department":"PRIVATE_WEALTH","version":2,"status":"ACTIVE","classification":"INTERNAL"}}
{"id":"DOC102","text":"Historical insufficient funds procedure: verify available balance.","category":"PAYMENTS","metadata":{"tenantId":"BANK001","country":"SG","department":"PRIVATE_WEALTH","version":1,"status":"EXPIRED","classification":"INTERNAL"}}
{"id":"DOC103","text":"Verify available balance and local payment charges for insufficient funds.","category":"PAYMENTS","metadata":{"tenantId":"BANK001","country":"IN","department":"PRIVATE_WEALTH","version":1,"status":"ACTIVE","classification":"INTERNAL"}}
{"id":"DOC104","text":"Investigate insufficient funds using account balance, credit limits and payment authorization.","category":"PAYMENTS","metadata":{"tenantId":"BANK001","country":"SG","department":"CORPORATE_BANKING","version":1,"status":"ACTIVE","classification":"INTERNAL"}}
{"id":"DOC105","text":"Verify account balance and transaction fees for insufficient funds.","category":"PAYMENTS","metadata":{"tenantId":"BANK002","country":"SG","department":"PRIVATE_WEALTH","version":1,"status":"ACTIVE","classification":"INTERNAL"}}
{"id":"DOC106","text":"Draft insufficient funds investigation and retry procedure.","category":"PAYMENTS","metadata":{"tenantId":"BANK001","country":"SG","department":"PRIVATE_WEALTH","version":3,"status":"DRAFT","classification":"INTERNAL"}}
JSONL
curl -s "$BASE/aip/knowledge/count"
```

Successful ingestion returns HTTP 204. Count includes any previously stored documents.

### Metadata filtering and semantic search

All supplied filters are combined with AND. Null or blank string filters are omitted. Version is an optional integer. PostgreSQL search accepts topK 1–100 and similarity threshold 0–1; RAG accepts topK 1–10.

```bash
curl -sS "$BASE/aip/knowledge/search" -H 'Content-Type: application/json' -d '{
  "query":"Payment failed due to insufficient funds",
  "topK":5,
  "minSimilarity":0.3,
  "filters":{"tenantId":"BANK001","category":"PAYMENTS","country":"SG","department":"PRIVATE_WEALTH","status":"ACTIVE","version":2,"classification":"INTERNAL"}
}'
```

Of the six sample documents, only DOC101 is eligible; actual retrieval also depends on similarity threshold and index behavior. Omit `filters` for unfiltered semantic search. The response includes `id`, `text`, `category`, `similarity` and `metadata`.

### Filtered RAG

```bash
RAG='{"question":"What should I investigate for insufficient funds?","topK":3,"minSimilarity":0.3,"provider":"OLLAMA","filters":{"tenantId":"BANK001","country":"SG","department":"PRIVATE_WEALTH","category":"PAYMENTS"}}'
curl -sS "$BASE/aip/knowledge/ask" -H 'Content-Type: application/json' -d "$RAG"
curl -sS "$BASE/ai/rag/ask" -H 'Content-Type: application/json' -d "$RAG"
```

`/aip/knowledge/ask` returns retrieval results only and does not enforce ACTIVE status. `/ai/rag/ask` generates an answer and returns question, answer, provider and sources. `RagService` forces status ACTIVE, even if the caller supplies EXPIRED or DRAFT. Change provider to OPENAI for cloud generation; retrieval still uses local Nomic embeddings. Only synthetic data should be used.

```bash
curl -sS "$BASE/ai/rag/ask" -H 'Content-Type: application/json' -d '{"question":"Insufficient funds procedure","topK":3,"minSimilarity":0.3,"provider":"OLLAMA","filters":{"tenantId":"BANK001","country":"UK"}}'
```

If no matching documents exist, the response contains `sources: []` and the message `Insufficient relevant knowledge to answer the question.` No generative model call is made. Query embedding still occurs. There is no automatic threshold relaxation.

**Migration:** Existing documents without status metadata are excluded from ACTIVE-only RAG. Re-ingest them with the correct metadata; do not blindly mark historical policies active. Existing in-memory documents are unaffected.

### Advisor-based RAG (Day 6.6)

The Maven dependency `org.springframework.ai:spring-ai-advisors-vector-store` is managed by the existing Spring AI 1.1.0 BOM. `AdvisorRagController` exposes a separate endpoint, and `AdvisorRagService` reuses the existing `RagRequest`, `RagResponse`, `MetadataFilterUtil`, `SearchResult`, `VectorStore` and provider factory. No additional database or embedding model is required.

```bash
curl -sS "$BASE/ai/rag/advisor/ask" -H 'Content-Type: application/json' -d "$RAG"
```

The service builds a request-specific `SearchRequest` with topK, similarity threshold and metadata expression, forcing status ACTIVE. It constructs `QuestionAnswerAdvisor` with order 100 and selects the requested ChatClient through the provider factory. The advisor retrieves documents and augments the prompt automatically. The service reads `QuestionAnswerAdvisor.RETRIEVED_DOCUMENTS` from `ChatClientResponse.context()` and maps the documents to source DTOs without a second retrieval.

| Capability | Manual RAG | Advisor RAG |
|---|---|---|
| Retrieval | SemanticSearchService / PgVectorRepository | QuestionAnswerAdvisor / VectorStore |
| Prompt augmentation | Explicit context with document IDs | Built-in advisor template |
| Metadata filters | Request-specific, ACTIVE enforced | Request-specific, ACTIVE enforced |
| Sources | Direct retrieval results | Advisor response context |
| Empty retrieval | Skips generative call | Checks after generative call |
| Citation validation | Not implemented | Not implemented |

The advisor endpoint returns the same insufficient-knowledge message and empty sources when no documents are retrieved, but **the generative call has already occurred**. This is a deliberate comparison with manual RAG, not a pre-generation guard. Source metadata returned by the API is not proof that the model cited or used each document.

#### Compare latency and empty retrieval

```bash
for path in ai/rag/ask ai/rag/advisor/ask; do
  curl -sS -o "${path//\//-}.json" -w "$path: %{time_total}s\n" \
    "$BASE/$path" -H 'Content-Type: application/json' -d "$RAG"
done
EMPTY_RAG='{"question":"Insufficient funds procedure","topK":3,"minSimilarity":0.3,"provider":"OLLAMA","filters":{"tenantId":"BANK001","country":"UK"}}'
for path in ai/rag/ask ai/rag/advisor/ask; do
  curl -sS "$BASE/$path" -H 'Content-Type: application/json' -d "$EMPTY_RAG"
  echo
done
```

Warm up the model, repeat measurements and compare response time, token usage in observability logs, source IDs and empty-retrieval behavior. No benchmark results are claimed here. Change the provider to OPENAI to test cloud generation with the same local embeddings; use synthetic data only.

### Postman

Import `postman/GenAI.postman_collection.json` into Postman. Use the API reference above for the current routes and configure the local base URL and any required request variables. Do not store API keys in exported collections.

### In-memory comparison and deletion

```bash
curl -s "$BASE/ai/knowledge/documents" -H 'Content-Type: application/json' -d '{"id":"MEM001","text":"Verify available balance","category":"PAYMENTS"}'
curl -s "$BASE/ai/knowledge/search" -H 'Content-Type: application/json' -d '{"query":"Insufficient funds","topK":3,"minSimilarity":0.3}'
curl -s "$BASE/ai/knowledge/count"
curl -X DELETE "$BASE/ai/knowledge/documents/MEM001"
curl -X DELETE "$BASE/aip/knowledge/documents/DOC106"
```

The two stores are independent. In-memory ingestion does not populate PostgreSQL or the RAG knowledge base.

## PostgreSQL implementation

`SemanticSearchService` maps business document IDs to deterministic UUIDs, stores original IDs, categories and six additional attributes as metadata, and delegates ingestion/search/deletion to `PgVectorRepository`. The repository uses Spring AI VectorStore and JdbcTemplate for count. `MetadataFilterUtil` builds equality predicates with `FilterExpressionBuilder`, combines them using AND and passes the expression to `SearchRequest.Builder.filterExpression`. Filtering is delegated to the database, not performed on the returned Java list. Approximate HNSW searches with selective filters can return fewer than topK results. The configured table is `public.vector_store`, with 768-dimensional vectors and HNSW cosine indexing. Schema initialization is enabled for development; existing-table removal is disabled.

```sql
SELECT id, content, metadata, vector_dims(embedding) AS dimensions
FROM public.vector_store;
SELECT indexname, indexdef FROM pg_indexes WHERE tablename = 'vector_store';
SELECT metadata->>'documentId' AS document_id, metadata->>'status' AS status
FROM public.vector_store
WHERE metadata->>'tenantId' = 'BANK001' AND metadata->>'country' = 'SG';
```

Run SQL via `docker exec -it banking-ai-postgres psql -U banking_user -d banking_ai`. Restart the application and check `/aip/knowledge/count` to verify persistence. Re-ingest an existing ID and verify that only one row remains for that ID.

## Design considerations and known limitations

- Standard advisor RAG invokes the generative model before checking empty sources; retain manual RAG for strict no-generation-on-empty requirements.

- Use the same embedding model and compatible configuration for ingestion and query. Changing the chat model does not require re-embedding; changing the embedding model generally does.
- Use thresholds between 0 and 1 for pgvector search. The dedicated PgSearchRequest and RagRequest declare a 0–1 threshold range.
- Metadata filters are caller-supplied search criteria, not authorization. Tenant isolation, authenticated permissions and database access controls are not implemented. Count, deletion and ingestion are not tenant-scoped.
- UUIDs are derived from document ID alone; IDs must be globally unique. Tenant/version-aware IDs and document lifecycle enforcement are future work. ACTIVE status alone does not guarantee a single latest version.
- Retrieved sources and prompt instructions do not guarantee factual grounding or valid citations. Post-generation validation is future work.
- Chat memory is process-local, not tenant-isolated or durable. No production authentication or authorization is demonstrated.
- The direct payment API uses configured investigation rules; required information should not be treated as verified missing data without checking supplied fields.
- Only synthetic or approved non-sensitive data should be sent to cloud models. The provider header is a prototype, not an authorization mechanism.
- Use managed secrets, restricted Actuator access, database migrations and tested connection pools for production. Automatic schema initialization is a development convenience.
- The count SQL is tied to the configured default table name. Keep it aligned if changing schema/table configuration.

## Roadmap

Document ingestion and chunking (Day 7); authenticated access control; hybrid search and reranking; RAG evaluation and citation validation; tool calling and MCP; agent workflows with human approval; resilience, security and deployment.

## Verification status

PostgreSQL/pgvector configuration, metadata filtering, manual RAG, AdvisorRagService, AdvisorRagController and the vector-store advisor Maven dependency are present in the latest source archive (Archive(4).zip). The README reflects static source inspection; an independent build and runtime test were not performed during documentation generation.
