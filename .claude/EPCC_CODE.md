# Implementation: F11 — Latency measurement

**Mode**: default | **Date**: 2026-09-02 | **Status**: Complete (one instrumentation bug found and fixed before trusting the numbers)

## 1. Changes (9 files: 2 new, 7 modified)
**Created**: `RequestIdFilter.java`, `docs/latency-report.md`.
**Modified**: `McpKnowledgeRetriever.java`, `AnthropicLlmClient.java`, `QuestionController.java` (MDC fix), both `application.yml` files, `SearchKnowledgeController.java`, `HttpQueryEmbeddingProvider.java`, `OpenSearchKnnRepository.java`.

## 2. Quality
Backend 23/23, mcp-knowledge-server 6/6 — both unaffected by instrumentation (logging only).
**Real cross-process correlation verified**: the same `requestId` appears in both backend and MCP logs for a given request — not asserted, observed directly in the captured logs.

## 3. Decisions
**Bug found before trusting the data**: MDC is thread-local; the SSE endpoint's actual work runs on a spawned background thread, so naive instrumentation would have (a) lost requestId correlation between backend and MCP for every streaming request, and (b) reported near-zero "end-to-end" latency (the controller returns as soon as the `SseEmitter` exists, not when streaming finishes) — confirmed empirically (1–47ms) before the fix. Fixed by capturing MDC + a start timestamp before spawning the thread, re-applying MDC inside it, and logging `end_to_end` from the actual completion callback.
**Key finding**: retrieval (embedding + OpenSearch + MCP overhead) averages 78.4ms — ~1.7% of end-to-end latency. The LLM dominates (avg 4.49s total, 1.75s to first token). Full breakdown and per-question numbers in `docs/latency-report.md`.

## 4. Handoff
**Run**: user's call — commit, then F12 (final E2E + docs), the last feature in Etapa 1.
**Blockers**: None.
**TODOs**: None new.

---

## Context Used
**Planning**: EPCC_PLAN.md §Phase 11
**Exploration**: codex plan §20 (exact stage names required), §21 (requestId propagation requirement)
