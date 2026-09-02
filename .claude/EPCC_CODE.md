# Implementation: F03 — MCP + OpenSearch real integration

**Mode**: default | **Date**: 2026-09-02 | **Status**: Complete (F02 skipped for now, by user instruction)

## 1. Changes (4 new files, 2 rewired, 1 deleted, 2 pom.xml bumped)
**Created**: `embedding-service/` (FastAPI + sentence-transformers sidecar — `POST /embed`, `GET /health`, Dockerfile, docker-compose.yml).
**Created**: `mcp-knowledge-server/.../embedding/{QueryEmbeddingProvider,HttpQueryEmbeddingProvider}.java`.
**Created**: `mcp-knowledge-server/.../repository/OpenSearchKnnRepository.java` — replaces `StubOpenSearchRepository.java` (deleted).
**Modified**: `KnowledgeSearchService.java` — real embed-then-search flow, configurable `top-k`.
**Modified**: `backend/pom.xml`, `mcp-knowledge-server/pom.xml` — `java.version` 17 → 21 (user installed JDK 21 mid-session; resolves F01's logged deviation).

## 2. Quality
**Tests**: `mvn test` 3/3 green on both modules, JDK 21.
**Manual E2E validation (real, not mocked)**: `docker compose up -d` for `embedding-service`; started `mcp-knowledge-server` against the live `opensearch-node` container (467 docs). Three real questions against `finkok-manual` all returned topically correct top-3 chunks at ~0.91–0.92 cosine score. Blank-question → 400 preserved. Index count unchanged (467) after querying.

## 3. Decisions
**Scope order**: F02 (Contracts, pure documentation) skipped for now per explicit user instruction, jumping to F03. Not a technical blocker — F01's interfaces already function as the de facto contract.
**Bug found and fixed, not anticipated by the plan**: `java.net.http.HttpClient`'s default settings silently drop the POST body against uvicorn (plaintext HTTP/2 upgrade attempt confuses it), and even after forcing HTTP/1.1, a *shared* client's pooled keep-alive connection throws `EOFException` on the second call onward. Fix: force `HTTP_1_1` and build a fresh `HttpClient` per call in both new HTTP-calling classes — negligible overhead at one call per question, avoids fighting the JDK's restricted-header list (can't set `Connection: close` directly).

## 4. Handoff
**Run**: user's call — backfill F02 (Contracts) or continue to F04 (MCP Client in Spring).
**Blockers**: None. `embedding-service` and `opensearch-node` running in Docker; `mcp-knowledge-server` stopped after validation.
**TODOs**: Still zero commits on this repo despite F00/F01/F03 all verified — worth raising with the user.

---

## Context Used
**Planning**: EPCC_PLAN.md §Phase 3 (Gate 3, Task 9a/9b embedding-service decision from the earlier AWS-portability discussion)
**Exploration**: docs/current-rag-discovery.md (exact query text, model, no-normalization, k=3, no-filter, knn DSL — all reproduced verbatim)
