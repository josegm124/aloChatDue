# Implementation: F10 — Resiliency

**Mode**: default | **Date**: 2026-09-02 | **Status**: Complete (one real gap found and fixed)

## 1. Changes (8 files: 4 new, 4 modified)
**Created**: `LlmProviderException.java`, `ErrorMessages.java`, `GlobalExceptionHandlerTest.java`.
**Modified**: `AnthropicLlmClient.java` (error wrapping), `GlobalExceptionHandler.java` (502 mapping), `QuestionController.java` (SSE error event), `ApiClient.ts`/`App.tsx` (handle SSE error).

## 2. Quality
**Unit**: `GlobalExceptionHandlerTest` (2 tests) — correct HTTP status, no leaked exception detail. Backend default suite: 23/23.
**Live, all 6 cases with real induced failures**:
| Case | Action | Result |
|---|---|---|
| A - OpenSearch down | `docker stop` | 503 in 148ms, recovered cleanly after restart |
| B - MCP down | `kill -9` | 503 in 9ms |
| C - Bad API key | garbage `LLM_API_KEY` | 502, clean message, no leak |
| D - Blank question | — | 400 (already covered) |
| E - Irrelevant context | real out-of-scope question | Claude answered from general knowledge, explicitly flagged the question wasn't Finkok-related |
| F - Long question | 2545 chars | single request, 200 in 1.3s |

## 3. Decisions
**Gap found before testing, not during**: `AnthropicLlmClient.generate()` had zero error handling — would have surfaced provider failures as an uncaught exception rather than the plan's required 502. Fixed with `LlmProviderException` + a shared `ErrorMessages` helper reused by both the JSON error body (non-streaming) and the SSE `error` event (streaming) — one source of truth for user-facing error text.

## 4. Handoff
**Run**: user's call — commit, then F11 (latency measurement).
**Blockers**: None.
**TODOs**: None new.

---

## Context Used
**Planning**: EPCC_PLAN.md §Phase 10 (resiliency matrix)
**Exploration**: codex plan §18 (insufficient-context behavior), §19 (error code table)
