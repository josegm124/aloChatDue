# Implementation: F06 — PromptBuilder

**Mode**: default | **Date**: 2026-09-02 | **Status**: Complete (with a regression found and fixed)

## 1. Changes (6 files: 4 new, 1 modified, 1 deleted, plus pom.xml)
**Created**: `RealPromptBuilder.java`, `RealPromptBuilderTest.java` (6 tests), `FakeLlmClientTest.java` (2 tests).
**Modified**: `FakeLlmClient.java` (chunk-counting fix), `backend/pom.xml` (surefire exclude).
**Deleted**: `StubPromptBuilder.java`.

## 2. Quality
**Tests**: default `mvn test` 18/18 (no live infra needed). Live integration test (explicit `-Dtest=...` run, real infra) 2/2.
**Regression caught and fixed**: swapping the prompt format broke `FakeLlmClient`'s chunk-count echo — it always reported 0 regardless of real retrieval, because it parsed a debug line (`"CHUNKS: N"`) that only the old stub ever produced. **Caught by F05's live integration test, not by any unit test** — the two fakes had never been exercised together against real data before. Fixed by counting `RealPromptBuilder`'s actual `[N]` markers instead; locked in with `FakeLlmClientTest`.

## 3. Decisions
**Prompt structure**: SYSTEM/CONTEXT/QUESTION per codex plan §15, verbatim rules (direct answer first, context as source of truth, no inventing, explicit if insufficient, language-matching, meeting-readable). Empty context gets an explicit marker string, not a blank section (plan §18 — the model must never infer context exists when it doesn't).
**Test hygiene**: `QuestionControllerLiveIntegrationTest` now excluded from the default `mvn test` (needs live infra) — was silently making the "default" test suite infra-dependent, which is exactly the kind of flakiness a fast unit-test tier shouldn't have.

## 4. Handoff
**Run**: user's call — commit, then F08 (Web App wiring) can proceed without the Anthropic API key while F07 stays blocked on it.
**Blockers**: F07 still needs the API key.
**TODOs**: None new.

---

## Context Used
**Planning**: EPCC_PLAN.md §Phase 6 (Gate 6)
**Exploration**: codex plan §15/§18 (prompt template, insufficient-context handling)
