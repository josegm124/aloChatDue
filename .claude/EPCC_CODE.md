# Implementation: F04 — MCP Client in Spring

**Mode**: default | **Date**: 2026-09-02 | **Status**: Complete

## 1. Changes (5 files: 3 new, 1 modified, 1 deleted)
**Created**: `McpKnowledgeRetriever.java`, `McpUnavailableException.java`, `GlobalExceptionHandler.java`, `McpKnowledgeRetrieverTest.java` (4 tests).
**Modified**: `KnowledgeChunk.java` (added `document` field, matching what MCP actually returns).
**Deleted**: `StubKnowledgeRetriever.java` (superseded).

## 2. Quality
**Tests**: backend `mvn test` 10/10 (4 new: success/requestId/500/connection-refused, via a JDK-built-in `HttpServer` fake MCP — no new test dependency, exercises real HTTP/parsing code).
**Real E2E** (all services live — `opensearch-node`, `embedding-service`, `mcp-knowledge-server`, `backend`): `POST /api/questions` real question → `{"answer":"Context received: 3 chunks"}`. Killed MCP → same endpoint → `503 {"error":"Knowledge base unavailable"}`.

## 3. Decisions
**Error mapping**: `McpUnavailableException` → `503` via `@RestControllerAdvice`, closing the gap `docs/contracts.md` had explicitly marked "⏳ F04" — not scope creep, it's what this feature's acceptance criteria implies.
**No retries**: per plan §26 ("no agregar retries agresivos") — a failure surfaces immediately as 503, no automatic retry.
**KnowledgeChunk gained `document`**: internal backend model, not the external Web contract (§1 of docs/contracts.md is untouched) — safe to extend now that real MCP responses are being parsed.

## 4. Handoff
**Run**: user's call — commit now, or continue to F05 (KnowledgeEngine orchestration, FakeLlmClient) — note F04's manual E2E test already covers most of what F05 asks for.
**Blockers**: None.
**TODOs**: `.gitignore`/tsbuildinfo cleanup from earlier still uncommitted alongside F04.

---

## Context Used
**Planning**: EPCC_PLAN.md §Phase 4 (Gate 4)
**Exploration**: docs/contracts.md §2-3 (search_knowledge contract, error-code table)
