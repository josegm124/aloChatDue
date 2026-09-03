# Meeting Knowledge Assistant — Etapa 1

A local RAG assistant: type a question, get an answer grounded in the `finkok-manual` knowledge
base (Finkok invoicing API documentation), streamed as it's generated.

```
Web App (React) → Spring Boot Backend → MCP Client → MCP Knowledge Server → OpenSearch
                        │                                        │
                        └── PromptBuilder → LlmClient (Claude) ──┘
```

This is Etapa 1 of a larger plan: a stable, decoupled text-question pipeline that Etapa 2 will
extend with voice input (audio → Speech-to-Text → question) without changing anything downstream
of the question itself.

## Components

| Directory | What it is |
|---|---|
| `web-app/` | React + TypeScript + Vite frontend |
| `backend/` | Spring Boot: `QuestionController`, `KnowledgeEngine`, MCP client, LLM adapter |
| `mcp-knowledge-server/` | MCP server: retrieves chunks from OpenSearch via a temporary REST transport (real MCP Streamable HTTP not yet wired) |
| `embedding-service/` | Python/FastAPI sidecar generating query embeddings (`intfloat/multilingual-e5-base`) |
| `docs/` | Discovery findings, frozen contracts, latency report |

## Running it locally

See **[`docs/local-run.md`](docs/local-run.md)** for exact step-by-step commands.

## Key documents

- [`docs/current-rag-discovery.md`](docs/current-rag-discovery.md) — the exact retrieval mechanism (query embedding, OpenSearch mapping, kNN query) this project reproduces, verified against the original source.
- [`docs/contracts.md`](docs/contracts.md) — frozen Web↔Backend and Backend↔MCP contracts.
- [`docs/latency-report.md`](docs/latency-report.md) — where the time goes (spoiler: almost entirely in LLM generation, not retrieval).
- `.claude/EPCC_PLAN.md` / `.claude/epcc-features.json` / `.claude/epcc-progress.md` — the implementation plan and session-by-session build log.

## What's real vs. what's stubbed

Everything in the diagram above is a real implementation, exercised against a live full stack
(not mocks) throughout development — OpenSearch actually holds 467 real document chunks, the
embedding service actually calls the real model, and the LLM adapter actually calls Claude.

Known interim points, documented as such rather than hidden:
- The MCP transport is a plain REST call standing in for real MCP Streamable HTTP — the retrieval logic itself (`SearchKnowledgeTool` → `KnowledgeSearchService` → `OpenSearchRepository`) is transport-agnostic, so swapping this later shouldn't require touching it.
- No chunk-window expansion (stitching neighboring chunks via `prev_chunk_id`/`next_chunk_id`) — the original system this reproduces doesn't do it either, so this stays at parity rather than adding a new capability.

## Out of scope for Etapa 1

Audio/Speech-to-Text, question detection, authentication, multi-tenancy, cloud deployment, a new
ETL pipeline, or any change to the OpenSearch index/RAG mechanism already validated by the
original system.
