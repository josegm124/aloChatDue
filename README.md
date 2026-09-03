# Meeting Knowledge Assistant

A local RAG assistant: ask a question — typed or spoken — get an answer grounded in the
`finkok-manual` knowledge base (Finkok invoicing API documentation), streamed as it's generated.

```
                              (Etapa 2) hold mic button → SpeechToText (browser)
                                                │
                                                ▼
Web App (React) → Spring Boot Backend → MCP Client → MCP Knowledge Server → OpenSearch
                        │                                        │
                        └── PromptBuilder → LlmClient (Claude) ──┘
```

**Etapa 1** built a stable, decoupled text-question pipeline. **Etapa 2** added voice input
(hold a button, speak, release) exactly as Etapa 1's own plan intended: it produces a `question`
string in the browser and hands it to the *same* `sendQuestion(question)` path typed input
already used — nothing downstream of the browser changed. See `.claude/EPCC_PLAN.md` for the
Etapa 2 plan.

## Components

| Directory | What it is |
|---|---|
| `web-app/` | React + TypeScript + Vite frontend, including push-to-talk voice input (`src/speech/`) |
| `backend/` | Spring Boot: `QuestionController`, `KnowledgeEngine`, MCP client, LLM adapter |
| `mcp-knowledge-server/` | MCP server: retrieves chunks from OpenSearch via a temporary REST transport (real MCP Streamable HTTP not yet wired) |
| `embedding-service/` | Python/FastAPI sidecar generating query embeddings (`intfloat/multilingual-e5-base`) |
| `docs/` | Discovery findings, frozen contracts, latency report |

## Running it locally

See **[`docs/local-run.md`](docs/local-run.md)** for exact step-by-step commands.

Voice input needs Chrome or Edge (the Web Speech API isn't available elsewhere) and mic
permission when the browser prompts for it. Typed input works in any browser regardless.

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
- **Speech-to-text is the browser's native Web Speech API** (`web-app/src/speech/WebSpeechProvider.ts`), not the final choice — it's built behind a `SpeechToTextProvider` interface specifically so a cheaper/better cloud STT can be swapped in later without touching `MicButton` or `useSpeechToText`.
- **Real transcription quality (accents, background noise, domain terms) hasn't been verified in this environment** — the dev sessions that built this had no physical microphone. The full pipeline was proven end-to-end with a scripted mock of the browser's speech API (see `.claude/epcc-progress.md` Session 21); verifying real speech is the next hands-on step on real hardware.

## Out of scope

Automatic/continuous question detection (voice input is push-to-talk, not passive listening),
multi-speaker meeting audio capture, cloud STT, authentication, multi-tenancy, cloud deployment,
a new ETL pipeline, or any change to the OpenSearch index/RAG mechanism already validated by the
original system.
