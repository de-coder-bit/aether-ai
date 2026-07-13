# Aether AI — Enterprise Document Intelligence & Conversational Agent Platform

Java 21 · Spring Boot 3.4 · Spring AI 1.0 · PostgreSQL · Pinecone · OpenAI

```
                        ┌──────────────────────────────────────────────┐
 PDF / DOCX / XLSX ───► │ A. DOCUMIND ENGINE                           │
                        │ Tika extract → SemanticTextSplitter (overlap)│
                        │ → OpenAI embeddings → Pinecone upsert        │
                        └──────────────┬───────────────────────────────┘
                                       │ vectors + metadata (docId, source,
                                       │ chunkIndex, governance)
 User query ──► ┌──────────────────────▼─────────────────┐
                │ B. RAG ORCHESTRATION                   │
                │ embed query → top-k retrieve →         │
                │ inject numbered context into strict    │
                │ anti-hallucination prompt → LLM →      │
                │ answer + [n] citations (sync / SSE)    │
                └──────────────────────┬─────────────────┘
                                       │
                ┌──────────────────────▼─────────────────┐
                │ C. AGENT / FUNCTION CALLING            │
                │ @Tool processRefund, createSupportTicket│
                │ LLM decides → Spring AI invokes Java   │
                └──────────────────────┬─────────────────┘
                                       │ logs + audits (PostgreSQL)
                ┌──────────────────────▼─────────────────┐
                │ D. ADMIN & GOVERNANCE API (RBAC ADMIN) │
                │ metrics · conversation history · audits │
                └────────────────────────────────────────┘
```

## Quick start

```bash
# 1. Infrastructure
docker compose up -d                 # PostgreSQL on :5432

# 2. Secrets
export OPENAI_API_KEY=sk-...
export PINECONE_API_KEY=...
export PINECONE_INDEX=aether-docs    # create index: 1536 dims, cosine metric
export JWT_SECRET=$(openssl rand -base64 64)

# 3. Run
mvn spring-boot:run                  # http://localhost:8080
```

Seeded users (dev only): `admin / ChangeMe123!` and `analyst / ChangeMe123!`.

## API surface

| Method | Endpoint | Role | Purpose |
|---|---|---|---|
| POST | `/api/v1/auth/register` | public | Create account (ROLE_USER) |
| POST | `/api/v1/auth/login` | public | Get JWT |
| POST | `/api/v1/documents/upload` | ANALYST+ | Multipart ingest (`file`, `governance`) |
| GET  | `/api/v1/documents` | ANALYST+ | Paged ingestion metadata |
| POST | `/api/v1/chat/query` | any auth | RAG answer + citations + latency |
| POST | `/api/v1/chat/stream` | any auth | SSE token stream |
| POST | `/api/v1/agent/execute` | ANALYST+ | Autonomous tool-calling workflows |
| GET  | `/api/v1/admin/metrics` | ADMIN | Query counts, avg latency, tool invocations |
| GET  | `/api/v1/admin/conversations` | ADMIN | Paged history (`?username=` filter) |
| GET  | `/api/v1/admin/audits` | ADMIN | Compliance trail |

## Demo flow

```bash
TOKEN=$(curl -s localhost:8080/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"ChangeMe123!"}' | jq -r .token)

curl -s localhost:8080/api/v1/documents/upload \
  -H "Authorization: Bearer $TOKEN" \
  -F file=@policy.pdf -F governance=CONFIDENTIAL

curl -s localhost:8080/api/v1/chat/query \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"query":"What is the refund window in the policy?"}'

curl -s localhost:8080/api/v1/agent/execute \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"instruction":"Customer wants money back for order ORD-1042"}'

curl -s localhost:8080/api/v1/admin/metrics -H "Authorization: Bearer $TOKEN"
```

## Design notes

- **Hallucination guard**: retrieval below the similarity threshold short-circuits to a grounded refusal — the LLM is never called without context.
- **Citations**: chunks are injected as numbered blocks; the model cites `[n]`, and `SourceRef` maps each block back to `filename#chunkIndex` + score.
- **Governance**: every vector carries a `governance` tag (PUBLIC → RESTRICTED); extend `retrieve()` with a Pinecone `filterExpression` for per-role filtering.
- **Function calling**: `@Tool` descriptions are the model's only invocation contract — they are written conservatively (explicit intent + identifiers required).
- **Errors**: RFC-7807 `ProblemDetail` everywhere (422 doc failures, 504 LLM timeouts, 413 oversize uploads, 401/403 auth).
- **Swap-ability**: change one starter (`spring-ai-starter-vector-store-milvus`) + yml block to move Pinecone → Milvus; `VectorStore` code is unchanged.

## Structure

```
src/main/java/com/aetherai/
├── config/      SecurityConfig · AiConfig · DataSeeder
├── user/        User · Role · UserRepository
├── security/    JwtService · JwtAuthFilter · Auth API
├── ingestion/   Tika extractor · SemanticTextSplitter · EmbeddingPipeline · upload API
├── rag/         RagOrchestrationService · PromptTemplates · Chat API
├── agent/       BusinessTools (@Tool) · AgentService · Agent API
├── admin/       ConversationLog · ComplianceAudit · MetricsService · Admin API
└── exception/   GlobalExceptionHandler (ProblemDetail)
```
