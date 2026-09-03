# Implementation: F09 — Streaming

**Mode**: default | **Date**: 2026-09-02 | **Status**: Complete

## 1. Changes (10 files: 6 new, 4 modified)
**Created (backend)**: `AnswerStreamListener`, `StreamingLlmClient`, `StreamingKnowledgeEngine`, `QuestionControllerStreamLiveIntegrationTest`.
**Modified (backend)**: `DefaultKnowledgeEngine` (implements streaming + fallback), `FakeLlmClient`/`AnthropicLlmClient` (implement `StreamingLlmClient`), `QuestionController` (`/api/questions/stream`), `DefaultKnowledgeEngineTest` (+3 tests).
**Modified (web-app)**: `ApiClient.ts` (`askQuestionStream`), `App.tsx`, `AnswerPanel.tsx`, `types.ts` (`streaming` status).

## 2. Quality
**Backend**: default suite 21/21 (no infra). `QuestionControllerStreamLiveIntegrationTest` (new, line-by-line SSE read, not buffered) 1/1 against live infra.
**Real browser verification**: raw curl confirmed 4 genuinely separate delta frames. Puppeteer + `MutationObserver` against real Claude streaming captured 34 distinct growing-length DOM states over ~1s — conclusive proof of incremental rendering. (The fake-provider run showed only 2 DOM states due to React 18 batching same-tick updates at near-zero localhost latency — a timing artifact of the zero-latency fake, not a bug; the protocol itself was already confirmed correct via curl's 4 separate frames.)

## 3. Decisions
**Callback interfaces, not `Publisher<T>`**: avoids adding WebFlux/Reactor for this alone; maps directly onto Spring MVC's `SseEmitter`.
**Fallback, not a duplicate engine**: `DefaultKnowledgeEngine.answerStream()` delegates to `StreamingLlmClient` when available, else sends the full answer as one delta + complete — exactly what codex plan §8 asks for.
**Web app SSE parsing**: `EventSource` can't POST, so `fetch` + manual `ReadableStream` parsing was necessary.

## 4. Handoff
**Run**: user's call — commit, then F10 (resiliency).
**Blockers**: None.
**TODOs**: None new.

---

## Context Used
**Planning**: EPCC_PLAN.md §Phase 9 (Gate 9)
**Skill**: `claude-api` Java streaming doc (`client.messages().createStreaming(...)`, `RawMessageStreamEvent`, `contentBlockDelta()`)
