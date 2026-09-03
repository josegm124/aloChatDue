# Implementation: F05 — KnowledgeEngine orchestration (FakeLlmClient)

**Mode**: default | **Date**: 2026-09-02 | **Status**: Complete

## 1. Changes (1 file)
**Created**: `backend/src/test/java/.../web/QuestionControllerLiveIntegrationTest.java` (2 tests).

## 2. Quality
**Tests**: backend `mvn test` 12/12 green, run against the full live stack (opensearch-node + embedding-service in Docker, mcp-knowledge-server via mvn). Real question → 200, non-zero chunk count in the FakeLlmClient echo (proves retrieval isn't a silent no-op). Blank question → 400 with all live infra running.

## 3. Decisions
`DefaultKnowledgeEngine`/`FakeLlmClient` needed no new code — both existed since F01. The actual gap between F04 and F05's Gate 5 was that F04's automated tests faked the MCP (JDK HttpServer) and its real-chain proof was a manual curl session, not an automated test. F05 closes that with a proper `@SpringBootTest` integration test, clearly documented as requiring live local infra (distinct tier from F04's fast fake-MCP unit tests).

## 4. Handoff
**Run**: user's call — commit now or bundle with F06 (PromptBuilder, next in plan order).
**Blockers**: None.
**TODOs**: None.

---

## Context Used
**Planning**: EPCC_PLAN.md §Phase 5 (Gate 5)
**Exploration**: F04's session notes flagged that F05 would likely be mostly-already-done — confirmed.
