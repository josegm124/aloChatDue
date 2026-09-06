# EPCC Progress Log — Meeting Knowledge Assistant (Etapa 1)

## Session 1: EXPLORE — 2026-09-02
**Target**: Greenfield workspace `~/Desktop/aloChatDue` for the "Meeting Knowledge Assistant" Etapa 1 plan (`~/Downloads/etapa-1-plan-desarrollo-codex.md`)
**Thoroughness**: Medium
**Output**: `.claude/EPCC_EXPLORE.md`

### Areas Explored
- Workspace: confirmed empty (no code, no CLAUDE.md, no git repo).
- OpenSearch: `finkok-manual` index restored earlier this session (467 chunks, 768-dim, `faiss`/`hnsw`/`cosinesimil`) from sibling repo `~/Desktop/la-macchinna` (data-only dump, no source code).
- Embedding mechanism: initially unresolved (Case B per plan §2.8 — no neural-search pipeline in OpenSearch). Resolved mid-session by consulting a separate Claude session with access to the real `load.py`/`search_test.py` source: `"query: " + question` prefix, `intfloat/multilingual-e5-base` via `sentence-transformers`, no normalization, no truncation override, `k=3`, no min_score, no filters, pure `knn` query DSL, no chunk-window stitching.

### Key Decisions Logged
- Workspace for the new project: `~/Desktop/aloChatDue` (this repo).
- LLM provider for Etapa 1: Anthropic (Claude) — API key not yet available, user will provide when Fase 7 is reached.
- EPCC workflow output files (`EPCC_EXPLORE.md`, `EPCC_PLAN.md`, `epcc-features.json`, `epcc-progress.md`) live inside `.claude/`, not the project root (explicit user instruction).

### Files Examined
`~/Downloads/etapa-1-plan-desarrollo-codex.md`, `~/Desktop/la-macchinna/README.md`, `docker-compose.yml`, `data/index_config.json`, `restore.py`, one sample doc from `data/documents.ndjson`.

### Handoff Notes
- Ready for: PLAN phase.
- Blockers: none remaining after the embedding-mechanism gap was closed.

### Git State
- `aloChatDue`: not a git repo at session start.

---

## Session 2: PLAN — 2026-09-02
**Target**: Etapa 1 implementation plan
**Output**: `.claude/EPCC_PLAN.md`, `.claude/epcc-features.json`

### Summary
Mapped the codex plan's 12 phases (+ Fase 0 discovery) into an EPCC task breakdown, all tasks <4h, with dependencies and risk ratings. One real open architectural decision surfaced during planning — how to run the Python-only embedding model (`intfloat/multilingual-e5-base`) from a Java/Spring MCP server — resolved with the user in favor of a small stateless Python/FastAPI sidecar (`embedding-service/`), chosen specifically for cheap future migration to AWS Lambda + API Gateway (pure `text -> vector` function, no session state).

### Plan Overview
- **Total Phases**: 13 (F00–F12)
- **Total Tasks**: 26 (subtasks across all features)
- **Estimated Effort**: ~32h core work, excluding wait time on the Anthropic API key
- **Critical Path**: F00 -> F01 -> F02 -> F03 -> F04 -> F05 -> F06 -> F07 -> F09 -> F10/F11 -> F12 (F08 branches off F05 in parallel with F06/F07)

### Feature Finalization
- Created `epcc-features.json` from `EPCC_PLAN.md` (no PRD/TRD existed to validate against — greenfield, plan is the source of truth).
- 13 features (F00–F12), all subtasks estimated ≤2.5h.
- Implementation order 1–13 set; dependencies mapped; acceptance criteria taken from the codex plan's per-phase Gates (0–9) and the Definition of Done (§35) for F12.
- F07 (real LLM adapter) marked `status: blocked`, `externalBlocker: "Anthropic API key not yet provided by user"` — does not block any other feature's dependency chain except F09 (streaming).

### Risk Assessment
| Risk | Impact | Mitigation |
|------|--------|------------|
| Query embedding mismatch vs. indexing | M | Already mitigated — exact mechanism verified against real source; validated empirically in F03. |
| Anthropic API key unavailable | M | F07 blocked in isolation; F00–F06, F08 unaffected. |
| MCP Streamable HTTP library maturity | M | Timebox as a spike in F01/F03; fallback documented if unstable. |
| 4th local moving part (`embedding-service/`) | L | Docker Compose entry, single `POST /embed` contract. |

### Next Session
Begin implementation with `/epcc-code F00` (Discovery closeout — mostly writing up already-known findings).

---

## Session 3: CODE F00 — 2026-09-02

### Summary
Wrote `docs/current-rag-discovery.md` (facts-only deliverable required by codex plan §22) from findings already gathered in EXPLORE/PLAN. No opinions, no code — pure documentation task. Gate 0 confirmed passed.

### Feature Progress
- F00: verified (2/2 subtasks complete)

### Work Completed
- `docs/current-rag-discovery.md` created: OpenSearch runtime/auth/mapping, embedding mechanism (prefix/pooling/normalization), current retrieval path and query DSL, Gate 0 answer table.
- `epcc-features.json`: F00 marked `status: verified`, `passes: true`.

### Files Modified
- `docs/current-rag-discovery.md` — new.
- `.claude/epcc-features.json` — F00 status update.

### Checkpoint Commit
Not yet committed — repo has no commits yet (see Git State below). Will commit after user confirms scope for the first commit (this file + F00 subtask, or wait for more of Phase 1).

### Handoff Notes
**Resume at**: `epcc-features.json` F01 (Skeleton).
**Next action**: `/epcc-code F01` — scaffold `backend/`, `mcp-knowledge-server/`, `web-app/`.
**Blockers**: None.

### Git State
- `aloChatDue`: git repo initialized, 0 commits, `docs/` and `.claude/` untracked/modified.

### Next Session
`/epcc-code F01`.

---

## Session 4: CODE F01 — 2026-09-02

### Summary
Scaffolded all three Etapa 1 components. All three compile, all tests pass, and all three actually start and serve — verified by running each, not just building.

### Feature Progress
- F01: verified (3/3 subtasks complete)

### Work Completed
- **backend/** (Spring Boot 3.3.4, Java 17, Maven): `QuestionController`, `KnowledgeEngine`/`DefaultKnowledgeEngine`, `KnowledgeRetriever`/`StubKnowledgeRetriever`, `PromptBuilder`/`StubPromptBuilder`, `LlmClient`/`FakeLlmClient`, domain records (`QuestionRequest`, `AnswerResponse`, `KnowledgeChunk`, `RetrievedContext`, `LlmRequest`, `LlmResponse`). `mvn test`: 3/3 passing. Manually verified running: `POST /api/questions {"question":"hola"}` → `{"answer":"Context received: 0 chunks"}` (200); blank question → 400.
- **mcp-knowledge-server/** (Spring Boot 3.3.4, Java 17): `SearchKnowledgeTool` (transport-agnostic), `KnowledgeSearchService`, `OpenSearchRepository`/`StubOpenSearchRepository`, plus a temporary `POST /tools/search_knowledge` REST endpoint standing in for real MCP Streamable HTTP (built in F04). `mvn test`: 3/3 passing.
- **web-app/** (React 18 + TypeScript + Vite 5): `QuestionForm`, `AnswerPanel`, `ApiClient` (real `fetch` to `/api/questions`, `VITE_API_BASE_URL`-driven), wired minimally in `App.tsx` (no loading/error state machine yet — that's F08's explicit scope). `npm run build` (tsc -b + vite build) succeeds; dev server verified serving 200 on :5173.
- Root `.gitignore` and `.env.example` added (all config keys from `application.yml` files, matching codex plan section 6 — no real values committed).

### Files Modified
- `backend/` — new Maven project (pom.xml + 13 Java files).
- `mcp-knowledge-server/` — new Maven project (pom.xml + 10 Java files).
- `web-app/` — new Vite project (package.json, tsconfig, vite.config, 6 source files).
- `.gitignore`, `.env.example` — new, repo root.
- `.claude/epcc-features.json` — F01 marked verified, deviations logged.

### Deviations (logged in epcc-features.json)
1. Java 17 instead of Java 21 — only 17 installed, installing 21 needs interactive sudo (same class of friction as the earlier Docker group-membership issue this session). Both LTS; plan names no Java-21-specific requirement.
2. `mcp-knowledge-server` exposes a temporary REST endpoint instead of real MCP Streamable HTTP — the core (`SearchKnowledgeTool` → `KnowledgeSearchService` → `OpenSearchRepository`) is transport-agnostic per plan section 10, so this is a placeholder at the transport edge only; real MCP wiring is F04's explicit scope.

### Known gap noted, not yet flagged as npm audit issue blocking anything
`npm audit`: 1 moderate (esbuild dev-server CORS advisory GHSA-67mh-4wv8-2f99, affects `vite@5.4.x`'s bundled esbuild, dev-server-only, not a production build risk), 1 high (transitive, same root cause). Fix requires a breaking Vite 8 upgrade — not applied without user confirmation since it may ripple through config/plugin API. Local single-developer MVP risk is low; revisit before any real deployment.

### Checkpoint Commit
Not yet committed — same as F00, holding for user's call on when to make the first commit.

### Handoff Notes
**Resume at**: `epcc-features.json` F02 (Contracts).
**Next action**: `/epcc-code F02` — `docs/contracts.md` + DTO serialization tests.
**Blockers**: None.

### Git State
- `aloChatDue`: still 0 commits. `backend/`, `mcp-knowledge-server/`, `web-app/`, `docs/`, `.gitignore`, `.env.example` all untracked.

### Next Session
`/epcc-code F02`.

---

## Session 5: CODE F03 — 2026-09-02 (F02 skipped for now, by explicit user instruction)

### Summary
User installed JDK 21 mid-session (resolving F01's logged deviation) and asked to jump straight to F03, skipping F02 (Contracts - pure documentation, not a technical blocker since F01's interfaces already serve as the de facto contract). Built the full real retrieval path: embedding-service (Python sidecar) + QueryEmbeddingProvider + OpenSearchKnnRepository, wired into KnowledgeSearchService. Validated end-to-end against the real finkok-manual index with real questions - not just unit tests.

### Feature Progress
- F01: Java 17->21 deviation resolved (both poms bumped, retested green).
- F03: verified (5/5 subtasks complete), done ahead of F02.

### Work Completed
- **Java 21 migration**: `backend/pom.xml` and `mcp-knowledge-server/pom.xml` `java.version` 17->21; both `mvn test` green on JDK 21.0.12 (JAVA_HOME set per-command via `export`, since env vars set in one Bash call don't persist to the next in this tool - not a system-wide default change).
- **embedding-service/** (new, Python/FastAPI + sentence-transformers 3.1.1): `POST /embed` reproduces the exact mechanism from docs/current-rag-discovery.md ("query: " prefix, intfloat/multilingual-e5-base, no normalization). Dockerfile (CPU-only torch via download.pytorch.org/whl/cpu to avoid a huge CUDA pull) + docker-compose.yml. Verified via `docker compose up -d`: `/health` 200, `/embed` returns a 768-dim vector.
- **QueryEmbeddingProvider/HttpQueryEmbeddingProvider** (mcp-knowledge-server): calls embedding-service over HTTP.
- **OpenSearchKnnRepository** (mcp-knowledge-server, replaces StubOpenSearchRepository which was deleted): real REST client to OpenSearch, exact knn query DSL from docs/current-rag-discovery.md, self-signed-cert trust matching restore.py's posture, parses hits into KnowledgeChunk with full metadata.
- **KnowledgeSearchService** rewired: embeds the question via QueryEmbeddingProvider, then searches, using `RETRIEVAL_TOP_K` (default 3) from config instead of a hardcoded value.
- **Bug found and fixed** (not in the plan, discovered during manual testing): `java.net.http.HttpClient`'s default HTTP/2-with-plaintext-upgrade-attempt drops the request body against uvicorn entirely (FastAPI saw `loc:["body"]` "missing" - confirmed via isolated repro scripts). Fixing `.version(HTTP_1_1)` alone wasn't enough - a *shared* client's reused keep-alive connection also got an `EOFException` on the 2nd+ call. Fix: force HTTP/1.1 **and** build a fresh `HttpClient` per call in both `HttpQueryEmbeddingProvider` and `OpenSearchKnnRepository`. Verified with back-to-back real questions after the fix - no more errors.
- **Manual validation against real content** (Task 11 / Gate 3): 3 real questions against `finkok-manual`, all returned topically correct top-3 chunks at ~0.91-0.92 cosine score (e.g. "¿Qué cabeceras requiere el login?" → the actual headers table). Index count unchanged (467) - confirmed retrieval doesn't mutate the index. Blank-question 400 still enforced end-to-end.

### Files Modified
- `backend/pom.xml`, `mcp-knowledge-server/pom.xml` - java.version 17->21.
- `embedding-service/` - new (requirements.txt, app/main.py, Dockerfile, docker-compose.yml).
- `mcp-knowledge-server/src/main/java/.../embedding/` - new (QueryEmbeddingProvider, HttpQueryEmbeddingProvider).
- `mcp-knowledge-server/src/main/java/.../repository/OpenSearchKnnRepository.java` - new; `StubOpenSearchRepository.java` - deleted (superseded).
- `mcp-knowledge-server/src/main/java/.../service/KnowledgeSearchService.java` - rewired to real dependencies.
- `.claude/epcc-features.json` - F01 deviation resolved, F03 verified with evidence.

### Deviations (logged in epcc-features.json)
Java HttpClient connection-reuse/h2c-upgrade issue against uvicorn - see "Bug found and fixed" above. Not a plan deviation exactly (the plan didn't specify HTTP client details) but worth flagging as a real gotcha for anyone else building a Java client against a Python/uvicorn sidecar.

### Checkpoint Commit
Still not committed - repo has 0 commits after F00, F01, F03. Should raise this with the user soon; a lot of verified work is sitting uncommitted.

### Handoff Notes
**Resume at**: F02 (Contracts, skipped) or F04 (MCP Client in Spring) - user's call.
**Next action**: ask user whether to backfill F02 or continue to F04.
**Blockers**: None. `embedding-service` (Docker), `opensearch-node` (Docker) both running; `mcp-knowledge-server` stopped after validation (restart via `OPENSEARCH_PASSWORD='...' mvn spring-boot:run` with JAVA_HOME set to the 21 JDK).

### Git State
- `aloChatDue`: still 0 commits. All of backend/, mcp-knowledge-server/, web-app/, embedding-service/, docs/ untracked.

### Next Session
Confirm F02 vs F04 with user; consider prompting for a first commit given the amount of verified, uncommitted work.

---

## Session 6: CODE F02 (backfilled) — 2026-09-02

### Summary
User chose: backfill F02, then commit, then F04. Wrote docs/contracts.md documenting the actual F01/F03 wire shapes (not aspirational design) plus DTO serialization tests in both modules.

### Feature Progress
- F02: verified (2/2 subtasks complete), done after F03 by explicit user instruction.

### Work Completed
- `docs/contracts.md`: Web->Backend, Backend->MCP (search_knowledge), transport note (temporary REST standing in for MCP until F04), KnowledgeEngine/LlmClient interfaces, domain records. Includes an honest error-code table marking which codes are implemented (400) vs planned (502/503/504, F04/F07).
- `backend/.../model/DtoSerializationTest.java` (3 tests): QuestionRequest deserialization, AnswerResponse exact wire shape, KnowledgeChunk round-trip.
- `mcp-knowledge-server/.../web/DtoSerializationTest.java` (3 tests): SearchKnowledgeRequest deserialization, SearchKnowledgeResponse round-trip with full metadata, empty-chunks array shape.
- Full suite: backend 6/6, mcp-knowledge-server 6/6, both green on JDK 21.

### Files Modified
- `docs/contracts.md` - new.
- `backend/src/test/java/.../model/DtoSerializationTest.java` - new.
- `mcp-knowledge-server/src/test/java/.../web/DtoSerializationTest.java` - new.
- `.claude/epcc-features.json` - F02 verified.

### Next Session
First commit (F00+F01+F02+F03 all verified), then F04 (MCP Client in Spring).

---

## Session 7: COMMIT + CODE F04 — 2026-09-02

### Summary
First commit made (`b0743b8`, 63 files, F00-F03). Then F04: real `McpKnowledgeRetriever` in the backend, replacing `StubKnowledgeRetriever`. Verified both with deterministic JDK-HttpServer-backed tests and a genuine E2E run against all live services.

### Feature Progress
- F04: verified (2/2 subtasks complete).

### Work Completed
- **First commit** `b0743b8`: F00-F03, 63 files. Caught and fixed a minor leak (`web-app/tsconfig.tsbuildinfo`, a `tsc` build artifact) - added `*.tsbuildinfo` to `.gitignore` and untracked it (staged for the next commit).
- **`backend/.../model/KnowledgeChunk.java`**: added `document` field (MCP already returns it; backend's stub-era record didn't carry it). Updated the one existing constructor call site (`DtoSerializationTest`).
- **`McpKnowledgeRetriever`** (replaces `StubKnowledgeRetriever`, deleted): real HTTP client to the MCP's `search_knowledge` contract (docs/contracts.md), `X-Request-Id` header per call for correlation, fresh `HttpClient` per call (same connection-reuse defensive pattern as F03), no retries (per plan: "no agregar retries agresivos").
- **`McpUnavailableException`** + **`GlobalExceptionHandler`** (`@RestControllerAdvice`): maps MCP/OpenSearch failures to `503 {"error":"Knowledge base unavailable"}`, closing a gap `docs/contracts.md` had marked "⏳ F04".
- **`McpKnowledgeRetrieverTest`** (4 tests, JDK built-in `com.sun.net.httpserver.HttpServer` as a fake MCP - no new test dependency): success path with full chunk/metadata parsing, `X-Request-Id` propagation, non-200 → `McpUnavailableException`, connection-refused → `McpUnavailableException`. All green.
- **Real E2E verification** (not just tests): started `mcp-knowledge-server` + `backend` against live `opensearch-node` + `embedding-service`. `POST /api/questions` with a real question → `{"answer":"Context received: 3 chunks"}` (FakeLlmClient still wired, as expected pre-F07). Killed the MCP process → same endpoint → `503 {"error":"Knowledge base unavailable"}`. Backend `mvn test`: 10/10 green.

### Files Modified
- `backend/.../model/KnowledgeChunk.java` - added `document` field.
- `backend/.../retriever/McpKnowledgeRetriever.java`, `McpUnavailableException.java` - new; `StubKnowledgeRetriever.java` - deleted.
- `backend/.../web/GlobalExceptionHandler.java` - new.
- `backend/src/test/java/.../retriever/McpKnowledgeRetrieverTest.java` - new (4 tests).
- `backend/src/test/java/.../model/DtoSerializationTest.java` - updated call site for the new `document` field.
- `.gitignore` - added `*.tsbuildinfo`; `web-app/tsconfig.tsbuildinfo` untracked (staged, not yet committed).
- `.claude/epcc-features.json` - F04 verified.

### Note for next session
F04's manual E2E test (`POST /api/questions` → real MCP → real OpenSearch → `FakeLlmClient` → HTTP response) already satisfies most of what F05's Gate 5 asks for. When picking F05, check whether it's mostly just formalizing what's already proven here rather than new work.

### Checkpoint Commit
Not yet committed (F04's changes + the tsbuildinfo cleanup are staged/pending). Ready for a commit whenever the user wants one.

### Handoff Notes
**Resume at**: user's call - F05 next in plan order, or commit first.
**Blockers**: None. All Docker services (`opensearch-node`, `embedding-service`) still running; `mcp-knowledge-server` and `backend` processes stopped after verification (restart both with `mvn spring-boot:run`, JAVA_HOME set to the JDK 21 path, `OPENSEARCH_PASSWORD` env var for the MCP one).

### Git State
- `aloChatDue`: 1 commit (`b0743b8`). F04 changes + `.gitignore`/tsbuildinfo cleanup uncommitted.

### Next Session
Confirm with user: commit F04 now, or continue to F05 first.

---

## Session 8: COMMIT + CODE F05 — 2026-09-02

### Summary
Committed F04 (`63f8d06`). Then F05: `DefaultKnowledgeEngine`/`FakeLlmClient` already existed since F01, so the real remaining work was the automated live-infra integration test Gate 5 actually asks for (F04's automated tests used a fake MCP; F04's real-chain proof was manual curl only).

### Feature Progress
- F05: verified (2/2 subtasks complete, first subtask essentially free since F01 already built it).

### Work Completed
- **Commit `63f8d06`**: F04 (McpKnowledgeRetriever, GlobalExceptionHandler, 4 tests) + tsbuildinfo cleanup, 12 files.
- **`QuestionControllerLiveIntegrationTest`** (2 tests, `@SpringBootTest` RANDOM_PORT + `TestRestTemplate`): asserts a real question through the full live chain returns 200 with a non-zero chunk count (proving retrieval actually happened, not a silent no-op), and that blank question still 400s with all live infra running. Requires opensearch-node + embedding-service (Docker) + mcp-knowledge-server (mvn) up beforehand - documented in the test's Javadoc as an infra-dependent integration test, distinct from F04's fake-MCP unit tests.
- Ran it for real: started mcp-knowledge-server against the live stack, `mvn test` → 12/12 green, live test included.

### Files Modified
- `backend/src/test/java/.../web/QuestionControllerLiveIntegrationTest.java` - new (2 tests).
- `.claude/epcc-features.json` - F05 verified.

### Checkpoint Commit
Not yet committed - F05's one new test file pending.

### Handoff Notes
**Resume at**: F06 (PromptBuilder) next in plan order.
**Blockers**: None. Docker services still up; mcp-knowledge-server/backend processes stopped after verification.

### Git State
- `aloChatDue`: 2 commits (`b0743b8`, `63f8d06`). F05's new test file uncommitted.

### Next Session
Confirm with user: commit F05 now vs. bundle with F06.

---

## Session 9: COMMIT F05 + CODE F06 — 2026-09-02

### Summary
Committed F05 (`c92987c`). Then F06: real `PromptBuilder` per codex plan §15. This caught a genuine regression - swapping the prompt format broke `FakeLlmClient`'s chunk-count parsing, and F05's live integration test caught it (a unit test wouldn't have, since `FakeLlmClient` and `RealPromptBuilder` were never tested together before). Fixed properly, locked in with a new unit test, and fixed a related test-hygiene gap: the live integration test needed excluding from the default `mvn test` run.

### Feature Progress
- F06: verified (2/2 subtasks complete, plus one regression found-and-fixed along the way).

### Work Completed
- **`RealPromptBuilder`** (replaces `StubPromptBuilder`, deleted): SYSTEM/CONTEXT/QUESTION structure per codex plan §15 verbatim (direct-answer-first, use-context-as-source-of-truth, no-inventing, explicit-if-insufficient, language-matching, meeting-readable-length). Empty context renders an explicit marker string rather than an empty section (plan §18).
- **`RealPromptBuilderTest`** (6 tests): 1 chunk, several chunks (numbered), 0 chunks (explicit marker), large chunk text not truncated, long question not truncated, system instructions present.
- **Regression found**: `FakeLlmClient` used to parse a `"CHUNKS: N"` line that only `StubPromptBuilder` ever emitted - `RealPromptBuilder`'s actual format has no such line, so after the swap `FakeLlmClient` silently always reported 0 chunks. `QuestionControllerLiveIntegrationTest` (F05, run against real live infra) caught this immediately: real question → `{"answer":"Context received: 0 chunks"}` when it should have been 3. **No unit test would have caught this** - it only surfaced because the two "fake" pieces (FakeLlmClient + RealPromptBuilder) were exercised together against real data.
- **Fix**: `FakeLlmClient` now counts `RealPromptBuilder`'s actual `[N]` chunk markers via regex instead of a dedicated debug line. Added `FakeLlmClientTest` (2 tests, using the real `RealPromptBuilder` - not a mock) to lock this contract in.
- **Test hygiene fix**: `backend/pom.xml` now excludes `**/*LiveIntegrationTest.java` from the default surefire run (`mvn test`) - that test requires live infra (opensearch-node + embedding-service + mcp-knowledge-server) and was failing the default build once MCP was stopped. Run explicitly via `mvn test -Dtest=QuestionControllerLiveIntegrationTest`. Verified both modes: default `mvn test` → 18/18 without any infra running; explicit run with infra up → 2/2.

### Files Modified
- `backend/.../prompt/RealPromptBuilder.java` - new; `StubPromptBuilder.java` - deleted.
- `backend/src/test/java/.../prompt/RealPromptBuilderTest.java` - new (6 tests).
- `backend/.../llm/FakeLlmClient.java` - fixed chunk-counting logic.
- `backend/src/test/java/.../llm/FakeLlmClientTest.java` - new (2 tests).
- `backend/pom.xml` - surefire exclude for `*LiveIntegrationTest.java`.
- `.claude/epcc-features.json` - F06 verified, regression logged as a deviation.

### Checkpoint Commit
Not yet committed.

### Handoff Notes
**Resume at**: F07 (real LLM adapter) - blocked on Anthropic API key - or F08 (Web App wiring, can run in parallel per the plan).
**Blockers**: F07 still needs the Anthropic API key from the user.

### Git State
- `aloChatDue`: 3 commits. F06's changes uncommitted.

### Next Session
Confirm with user: commit F06, then pick F08 (doesn't need the API key) while F07 waits.

---

## Session 10: CODE F08 — 2026-09-02

### Summary
Committed F06 (`08589d1`). Then F08 (Web App wiring), chosen over F07 since it doesn't need the Anthropic API key. Built the full idle/loading/success/error state machine and, critically, **actually tested it in a real headless Chrome browser via Puppeteer** (per the `run` skill's guidance for UI changes) rather than trusting `npm run build` alone - this caught a real bug that curl-based backend testing structurally cannot catch.

### Feature Progress
- F08: verified (1/1 subtask, done at 2.5h vs. planned 2h - the extra 0.5h was the CORS debugging round-trip).

### Work Completed
- **`ApiClient.ts`**: added `ApiError` class carrying the HTTP status (0 for network failure), so the UI can show status-specific messages.
- **`QuestionForm.tsx`**: Enter submits (Shift+Enter for newline), submit disabled while loading or blank, clears the field after a successful submit.
- **`AnswerPanel.tsx`** + **`types.ts`**: `QuestionStatus` = idle/loading/success/error; loading shows "Pensando...", error shows a Spanish message, the last answer stays visible through a subsequent question's loading/error (per plan's "conservar la respuesta visible").
- **`App.tsx`**: orchestrates the state machine, maps `ApiError` status codes to Spanish messages (400/503/502/network), has a defense-in-depth guard against concurrent submits beyond what `QuestionForm`'s own `disabled` prop already blocks.
- **Real bug found via browser testing, not curl**: the backend had **no CORS configuration**. Chrome blocked every request from the web-app's origin with a preflight failure - `curl` never exercises CORS (it's a browser-enforced policy), so none of the earlier backend-only verification could have caught this. Fixed: `WebConfig` (`WebMvcConfigurer`) allowing `WEB_APP_ORIGIN` (configurable, defaults to `http://localhost:5173`, added to `.env.example`) on `/api/**`.
- **Verification method**: wrote a Puppeteer script (`google-chrome` + `puppeteer-core`, installed ad hoc in the scratchpad, not added to the repo) that drives the actual running app: types a question, presses Enter, watches for the loading state, waits for a real answer, checks the field clears and the button re-enables, then does a genuine double-click during loading and confirms only one request lands and the app recovers cleanly. All against the live full stack (OpenSearch + embedding-service + mcp-knowledge-server + backend + Vite dev server). Confirmed zero console errors besides a harmless missing favicon.

### Files Modified
- `backend/.../web/WebConfig.java` - new (CORS).
- `backend/src/main/resources/application.yml`, `.env.example` - `WEB_APP_ORIGIN`.
- `web-app/src/api/ApiClient.ts` - `ApiError` class.
- `web-app/src/components/QuestionForm.tsx` - Enter-to-submit, clear-on-submit, disabled states.
- `web-app/src/components/AnswerPanel.tsx`, `web-app/src/types.ts` (new) - status-aware rendering.
- `web-app/src/App.tsx` - state machine + error message mapping.
- `.claude/epcc-features.json` - F08 verified, both real findings logged as deviations.

### Checkpoint Commit
Not yet committed.

### Handoff Notes
**Resume at**: F07 (real LLM adapter) still blocked on the Anthropic API key; F09 (streaming) also needs F07 first. Remaining unblocked plan-order work is thin until the key arrives - F10/F11 (resiliency, latency) also sit downstream of F09.
**Blockers**: F07 needs the Anthropic API key from the user.

### Git State
- `aloChatDue`: 4 commits. F08's changes uncommitted.

### Next Session
Commit F08. Then: wait for the API key (F07), or start F10's resiliency test matrix early against what already exists (OpenSearch down / MCP down / empty question / 0 chunks all already testable without F07).

---

## Session 11: COMMIT F08 + CODE F07 — 2026-09-02

### Summary
Committed F08 (`99539f5`). User provided the Anthropic API key and explicitly requested "the cheapest model after Haiku" - loaded the `claude-api` skill to confirm current model IDs/pricing rather than trusting memory, confirmed Sonnet 5 ($2/$10 per MTok) is the tier directly above Haiku 4.5 ($1/$5), and that an explicit user cost instruction overrides the skill's own claude-opus-5 default. Implemented F07 (real LLM adapter) and verified it against the live full stack with a real Claude call.

### Feature Progress
- F07: verified (2/2 subtasks complete).

### Work Completed
- **Security**: confirmed root `.env` is gitignored (`git check-ignore -v`) before writing the API key there - never echoed the key in any chat message or committed file.
- **`AnthropicLlmClient`**: uses `anthropic-java` 2.34.0 (added to `backend/pom.xml`), model `claude-sonnet-5`, plain non-streaming `client.messages().create(...)` call, `maxTokens=2048`.
- **Provider selection**: `FakeLlmClient` and `AnthropicLlmClient` both `@Component` with `@ConditionalOnProperty(name = "mka.llm.provider", ...)` - `fake` (default, `matchIfMissing=true`) vs `anthropic`. This IS the plan's "LlmClientFactory" (codex plan §16) done the Spring-idiomatic way: exactly one `LlmClient` bean exists at a time, chosen by `LLM_PROVIDER`, no separate factory class needed.
- **Real E2E, manual first**: started the full live stack (OpenSearch + embedding-service + mcp-knowledge-server + backend with `LLM_PROVIDER=anthropic`), asked "¿Qué cabeceras requiere el login?" - Claude answered in Spanish, direct-answer-first, correctly citing `Content-Type`/`Accept`/`Authorization` from the real retrieved chunk, and **honestly flagged** that the context didn't confirm these headers were login-specific rather than asserting it - exactly the "no inventes... si el contexto no contiene la respuesta, dilo claramente" behavior the prompt asks for.
- **Automated**: `QuestionControllerAnthropicLiveIntegrationTest` (new, excluded from the default suite like its F05 sibling - needs `LLM_PROVIDER=anthropic` + a real key, not just infra) asserts the answer is NOT the `FakeLlmClient` sentinel string and DOES contain the real chunk's header names. 1/1 passing.
- Re-verified the default `mvn test` (no infra, no API key, `LLM_PROVIDER` unset) still passes 18/18 with `FakeLlmClient` auto-selected - confirms the conditional-bean provider switch doesn't leak into the fast test tier.

### Files Modified
- `backend/pom.xml` - `anthropic-java` 2.34.0 dependency.
- `backend/.../llm/AnthropicLlmClient.java` - new.
- `backend/.../llm/FakeLlmClient.java` - added `@ConditionalOnProperty`.
- `backend/src/test/java/.../web/QuestionControllerAnthropicLiveIntegrationTest.java` - new.
- `.env` (repo root, gitignored, NOT committed) - `LLM_PROVIDER=anthropic`, `LLM_API_KEY=...`.
- `.claude/epcc-features.json` - F07 verified.

### Checkpoint Commit
Not yet committed - F07's code changes pending (the `.env` itself is correctly never staged).

### Handoff Notes
**Resume at**: F09 (streaming) is next in plan order and now unblocked (F07 done). F10 (resiliency) can also proceed.
**Blockers**: None remaining for the rest of Etapa 1.

### Git State
- `aloChatDue`: 5 commits. F07's code changes uncommitted; `.env` correctly untracked (gitignored).

### Next Session
Commit F07. Then F09 (streaming) or F10 (resiliency) - both unblocked now.

---

## Session 12: COMMIT F07 + CODE F09 — 2026-09-02

### Summary
Committed F07 (`edb4660`). User said to commit and proceed with everything remaining, so this session covers F09 (streaming) start to finish, verified with both the fake and real LLM providers.

### Feature Progress
- F09: verified (2/2 subtasks complete).

### Work Completed
- **Backend streaming plumbing**: `AnswerStreamListener` (onDelta/onComplete/onError), `StreamingLlmClient`, `StreamingKnowledgeEngine` - plain callback interfaces, not the plan's suggested `Publisher<T>`, to avoid pulling in WebFlux/Reactor for this alone; maps cleanly onto Spring MVC's `SseEmitter`.
- `DefaultKnowledgeEngine` implements `StreamingKnowledgeEngine`: delegates to `StreamingLlmClient` when the active `LlmClient` supports it, else sends the full answer as a single delta then completes (codex plan section 8's explicit fallback - no duplicated engine). 3 new unit tests cover both paths plus the blank-question-as-onError case.
- `FakeLlmClient` now also implements `StreamingLlmClient` (streams word-by-word) so the whole pipe is testable without spending API credits.
- `AnthropicLlmClient` implements `StreamingLlmClient` via `client.messages().createStreaming(...)` (from the claude-api skill's Java streaming doc).
- `QuestionController` adds `POST /api/questions/stream` (`SseEmitter`, work done on a dedicated thread per request): `start` -> `delta`* -> `done` events, matching codex plan section 8.
- **Web app**: `ApiClient.askQuestionStream` parses `text/event-stream` manually via `fetch` + `ReadableStream` (EventSource can't send a POST body). `App.tsx` gained a `streaming` `QuestionStatus`; `AnswerPanel` renders the growing partial text live.
- **Real verification, not just build**: raw `curl -N` confirmed 4 genuinely separate SSE delta frames (word-by-word), not one lump response. A real headless-Chrome Puppeteer run with a `MutationObserver` (finer-grained than polling) showed only 2 distinct DOM states with the near-instant `FakeLlmClient` on localhost (React 18 batches same-tick updates) - re-ran against the **real Claude streaming** provider instead and captured **34 distinct growing-length DOM states over ~1 second**, conclusively proving genuine incremental rendering in the browser, which is what Gate 9 actually cares about (real generation latency, not the zero-latency fake).
- **New automated regression test**: `QuestionControllerStreamLiveIntegrationTest` reads the SSE response line-by-line (not buffered) via `java.net.http.HttpClient`, asserting `start` first, at least one `delta` with non-blank text, `done` last - 1/1 passing, works with either provider due to the fallback design.
- Backend default suite: 21/21 green (no infra needed); explicit live-infra tests (3 of them now: MCP retrieval, Anthropic grounding, SSE contract) all passing against the real stack.

### Files Modified
- `backend/.../engine/{AnswerStreamListener,StreamingLlmClient,StreamingKnowledgeEngine}.java` - new.
- `backend/.../engine/DefaultKnowledgeEngine.java` - implements `StreamingKnowledgeEngine`.
- `backend/.../llm/FakeLlmClient.java`, `AnthropicLlmClient.java` - implement `StreamingLlmClient`.
- `backend/.../web/QuestionController.java` - `POST /api/questions/stream`.
- `backend/src/test/java/.../engine/DefaultKnowledgeEngineTest.java` - 3 new streaming tests.
- `backend/src/test/java/.../web/QuestionControllerStreamLiveIntegrationTest.java` - new.
- `web-app/src/api/ApiClient.ts` - `askQuestionStream`.
- `web-app/src/App.tsx`, `AnswerPanel.tsx`, `types.ts` - `streaming` status.

### Checkpoint Commit
Not yet committed.

### Handoff Notes
**Resume at**: F10 (resiliency) next.
**Blockers**: None.

### Git State
- `aloChatDue`: 6 commits. F09's changes uncommitted.

### Next Session
Commit F09, then F10 (resiliency test matrix).

---

## Session 13: COMMIT F09 + CODE F10 — 2026-09-02

### Summary
Committed F09 (`141fdaf`). Then F10: found and fixed a real error-handling gap (AnthropicLlmClient had zero error handling), then ran all 6 resiliency cases against live infra with real failures induced (not simulated).

### Feature Progress
- F10: verified (1/1 subtask, done at 2h vs. planned 1.5h - the extra time was the LlmProviderException fix, not in the original scope but necessary to make Caso C behave per spec).

### Work Completed
- **Gap found before testing began**: `AnthropicLlmClient.generate()` had no try/catch at all - a real provider failure (bad key, rate limit, etc.) would have propagated as an uncaught exception, likely surfacing as a generic Spring 500 rather than the plan's required 502. Fixed: `LlmProviderException` (new), both `generate()` and `generateStream()` wrap SDK exceptions into it, `GlobalExceptionHandler` maps it to 502, and a new `ErrorMessages` helper centralizes the Spanish user-facing text so both the regular JSON error body and the SSE `error` event say the same thing. Added `GlobalExceptionHandlerTest` (2 tests) asserting correct HTTP status and that no stack trace/exception details leak into the response body.
- **SSE error event**: `QuestionController`'s `onError` now sends a proper `error` SSE event with friendly text before closing, instead of just aborting the connection. `ApiClient.askQuestionStream` parses it (`ApiError` with `status: -1` sentinel, since there's no HTTP status once a 200 stream has started); `App.tsx` displays it directly.
- **All 6 resiliency cases run against real induced failures**, not mocks or assumptions:
  - **A - OpenSearch down**: `docker stop opensearch-node` -> 503 in 148ms (fast, no hang). `docker start` + wait -> confirmed full recovery (real question -> real chunks again).
  - **B - MCP down**: `kill -9` the mcp-knowledge-server process -> 503 in 9ms.
  - **C - Bad API key**: `LLM_API_KEY` set to a garbage string, `LLM_PROVIDER=anthropic` -> 502, clean `{"error":"El proveedor de respuestas falló."}`, no leaked exception detail.
  - **D - Blank question**: 400 (already covered repeatedly since F01).
  - **E - Irrelevant/insufficient context**: asked "¿Cuál es la capital de Francia?" against the real Finkok index + real Claude. Claude answered from general knowledge **and explicitly said the question wasn't related to the meeting's Finkok/facturación context** - exactly the codex plan §18 behavior, produced by the real system, not asserted in a test.
  - **F - Long question**: 2545-character question -> single request, 200 OK in 1.3s, no artificial splitting anywhere (never implemented, so trivially satisfied, but end-to-end confirmed no truncation/crash either).
- Full backend suite re-verified: 23/23 (default, no infra).

### Files Modified
- `backend/.../llm/LlmProviderException.java` - new.
- `backend/.../llm/AnthropicLlmClient.java` - wraps SDK exceptions in both `generate()` and `generateStream()`.
- `backend/.../web/ErrorMessages.java` - new (shared error-message mapping).
- `backend/.../web/GlobalExceptionHandler.java` - `LlmProviderException` -> 502.
- `backend/.../web/QuestionController.java` - SSE `error` event before closing.
- `backend/src/test/java/.../web/GlobalExceptionHandlerTest.java` - new (2 tests).
- `web-app/src/api/ApiClient.ts` - handles the `error` SSE event.
- `web-app/src/App.tsx` - displays SSE-originated error text directly.
- `.claude/epcc-features.json` - F10 verified, gap logged as a note.

### Checkpoint Commit
Not yet committed.

### Handoff Notes
**Resume at**: F11 (latency measurement) next, then F12 (final E2E + docs) closes out Etapa 1.
**Blockers**: None.

### Git State
- `aloChatDue`: 7 commits. F10's changes uncommitted.

### Next Session
Commit F10, then F11 (latency instrumentation + measurement table).

---

## Session 14: CODE F11 — 2026-09-02

### Summary
Latency instrumentation via SLF4J MDC (requestId propagated Web -> Backend -> MCP, correlating log lines across both JVM processes) plus stage timing logs at every point codex plan §20 lists. Found and fixed a real instrumentation bug along the way (MDC doesn't cross thread boundaries) before the numbers could be trusted. Produced docs/latency-report.md from 5 real known questions against the live full stack.

### Feature Progress
- F11: verified (1/1 subtask, done at 1.5h vs. planned 1h - the extra 0.5h was the MDC-thread-propagation bug fix, found while building the instrumentation, not a separate task).

### Work Completed
- **`RequestIdFilter`** (backend, new): generates a UUID per HTTP request, puts it in MDC, adds `X-Request-Id` response header, logs `request_received`/`response_end`. Console log pattern (`application.yml`, both modules) now prints `[%X{requestId}]` on every line.
- **`McpKnowledgeRetriever`**: reads `MDC.get("requestId")` instead of generating its own random UUID, forwards it as `X-Request-Id` to the MCP; logs `mcp_start`/`mcp_end`.
- **`SearchKnowledgeController`** (MCP): reads the incoming `X-Request-Id` header, puts it in MDC for the duration of the request (falls back to a fresh UUID if missing - e.g. direct calls bypassing the backend).
- **`HttpQueryEmbeddingProvider`**, **`OpenSearchKnnRepository`** (MCP): log `embedding_start`/`embedding_end`, `opensearch_start`/`opensearch_end`.
- **`AnthropicLlmClient`**: logs `llm_start`, `llm_first_token` (streaming only), `llm_end`.
- **Bug found and fixed before the numbers were trustworthy**: SLF4J MDC is thread-local, and `QuestionController.askStream()` runs the actual work on a spawned background thread (`new Thread(...)`) - so the requestId set by `RequestIdFilter` on the Tomcat request thread never reached `McpKnowledgeRetriever`/`AnthropicLlmClient` (they'd each generate their own uncorrelated fallback UUID), and `RequestIdFilter`'s own `response_end` timing was meaningless for this endpoint (the controller method returns the instant the `SseEmitter` is created, well before streaming finishes - confirmed empirically: response_end fired in 1-47ms while the real work continued for seconds afterward). Fixed: capture `MDC.get("requestId")` and a start timestamp in `askStream()` *before* spawning the thread, re-apply MDC inside `runStream()`, and log `end_to_end` explicitly from the `onComplete`/`onError` callbacks (the actual completion point). Verified the fix works: backend and MCP logs now show the *same* requestId for the same request.
- **`docs/latency-report.md`**: 5 known questions run against the live stack (real OpenSearch + embedding-service + mcp-knowledge-server + real Claude streaming), 1 warm-up request discarded first (standard practice). Key finding: retrieval (embedding + OpenSearch + MCP round-trip) averages 78.4ms, ~1.7% of end-to-end latency - the LLM dominates (avg 4.49s total, 1.75s to first token). Documented practical implication: any future latency optimization work belongs on the LLM side, not retrieval.
- Full test suites re-verified: backend 23/23, mcp-knowledge-server 6/6.

### Files Modified
- `backend/.../web/RequestIdFilter.java` - new.
- `backend/.../retriever/McpKnowledgeRetriever.java` - MDC requestId, mcp_start/end logging.
- `backend/.../llm/AnthropicLlmClient.java` - llm_start/first_token/end logging.
- `backend/.../web/QuestionController.java` - MDC propagation fix + end_to_end logging for the streaming path.
- `backend/src/main/resources/application.yml`, `mcp-knowledge-server/src/main/resources/application.yml` - console log pattern with `%X{requestId}`.
- `mcp-knowledge-server/.../web/SearchKnowledgeController.java` - reads/propagates `X-Request-Id` via MDC.
- `mcp-knowledge-server/.../embedding/HttpQueryEmbeddingProvider.java`, `.../repository/OpenSearchKnnRepository.java` - stage timing logs.
- `docs/latency-report.md` - new.
- `.claude/epcc-features.json` - F11 verified, MDC bug logged as a deviation.

### Checkpoint Commit
Not yet committed.

### Handoff Notes
**Resume at**: F12 (final E2E + docs) - the last feature closing out Etapa 1.
**Blockers**: None.

### Git State
- `aloChatDue`: 8 commits. F11's changes uncommitted.

### Next Session
Commit F11, then F12: full manual E2E run, README/docs/local-run.md, Definition of Done validation.

---

## Session 15: CODE F12 — Etapa 1 complete — 2026-09-02

### Summary
Final feature. Wrote `README.md` and `docs/local-run.md`, then literally followed the documented steps from a cold process start (not from memory) to prove they actually work, finishing with a real browser E2E test. Validated all 28 Definition of Done items (codex plan §35) against concrete evidence accumulated across this session's 15 sessions. **Etapa 1 is complete: 13/13 features verified.**

### Feature Progress
- F12: verified (1/1 subtask). **All 13 features (F00–F12) now verified.**

### Work Completed
- **`README.md`** (new, repo root): architecture diagram, component table, pointers to `docs/local-run.md`/`contracts.md`/`current-rag-discovery.md`/`latency-report.md`, an honest "what's real vs. stubbed" section (temporary MCP transport, no chunk-window expansion), and explicit out-of-scope list.
- **`docs/local-run.md`** (new): exact, numbered commands for all 5 components (OpenSearch+restore, embedding-service, MCP, backend, web-app), a verification command after each step, a stop/cleanup section, the 4 test-suite invocation commands (default + 3 live-infra tests), and a troubleshooting section covering the real issues hit this session (Java version, dependency health, CORS).
- **Full E2E run, literally following the doc**: started all 5 components from a cold process state (OpenSearch/embedding-service were already running persistently; MCP/backend/web-app started fresh), running every documented verification `curl` command in sequence and confirming each matched what the doc promised - not assumed from memory of earlier sessions. Finished with a Puppeteer browser test: real question → loading state → full grounded streamed answer about invoicing an order, citing real manual content, zero console errors besides a harmless missing favicon.
- **Definition of Done validated, all 28 items** (codex plan §35):

| # | Item | Status | Evidence |
|---|---|---|---|
| 1 | Web App corre localmente | ✅ | This session's final E2E run |
| 2 | Tiene input manual | ✅ | `QuestionForm` |
| 3 | Acepta una pregunta por petición | ✅ | `QuestionRequest(String question)`, no batching anywhere |
| 4 | Spring Boot recibe la pregunta | ✅ | `QuestionController` |
| 5 | Existe KnowledgeEngine | ✅ | `DefaultKnowledgeEngine` |
| 6 | Spring NO consulta OpenSearch directamente | ✅ | Only via MCP; `McpKnowledgeRetrieverTest` |
| 7 | Existe un MCP Server independiente | ✅ | `mcp-knowledge-server/` separate process/module |
| 8 | Spring consume el MCP como cliente | ✅ | `McpKnowledgeRetriever` |
| 9 | MCP expone `search_knowledge` o equivalente | ✅ | `POST /tools/search_knowledge` |
| 10 | MCP consulta el OpenSearch existente | ✅ | `OpenSearchKnnRepository` against `finkok-manual` |
| 11 | Query semántica usa el mismo mecanismo de embeddings | ✅ | Verified against real source (F00); embedding-service reproduces it |
| 12 | MCP devuelve chunks relevantes | ✅ | Real scores ~0.91-0.92 across many test questions |
| 13 | KnowledgeEngine construye contexto | ✅ | `RetrievedContext` + `RealPromptBuilder` |
| 14 | Existe un LlmClient desacoplado del proveedor | ✅ | Interface + `FakeLlmClient`/`AnthropicLlmClient` via `LLM_PROVIDER` |
| 15 | Existe al menos un provider real funcional | ✅ | `AnthropicLlmClient`, `claude-sonnet-5` |
| 16 | El LLM genera una respuesta usando los chunks | ✅ | Repeatedly demonstrated, grounded + honest about gaps (F10 Caso E) |
| 17 | La Web App muestra la respuesta | ✅ | `AnswerPanel` |
| 18 | Streaming: la Web muestra incrementalmente | ✅ | F09, MutationObserver proof (34 growing DOM states) |
| 19 | Errores de OpenSearch/MCP/LLM se manejan | ✅ | F10, all 6 cases with real induced failures |
| 20 | No hay secretos hardcodeados | ✅ | All via env vars; `.env` gitignored, verified before every write |
| 21 | Existen métricas de latencia | ✅ | F11, `docs/latency-report.md` |
| 22 | Existen pruebas unitarias esenciales | ✅ | 23 backend + 6 MCP tests |
| 23 | Prueba de integración backend → MCP | ✅ | `McpKnowledgeRetrieverTest` + `QuestionControllerLiveIntegrationTest` |
| 24 | Prueba E2E manual documentada | ✅ | This session |
| 25 | README con instrucciones exactas | ✅ | `README.md` + `docs/local-run.md`, followed literally and confirmed working |
| 26 | No se implementó audio/STT/question detection | ✅ | Correctly untouched |
| 27 | Cambiar LLM_PROVIDER no reescribe KnowledgeEngine | ✅ | `@ConditionalOnProperty` bean swap |
| 28 | Mover OpenSearch a cloud no cambia el contrato Web App | ✅ | Web App only knows `/api/questions[/stream]`; `OPENSEARCH_URL` is MCP-internal config |

### Files Modified
- `README.md` - new.
- `docs/local-run.md` - new.
- `.claude/epcc-features.json` - F12 verified; **all 13 features now verified**.

### Checkpoint Commit
Not yet committed.

### Handoff Notes
**Etapa 1 is done.** Next real milestone is Etapa 2 (voice input) per the original codex plan §41-42 — out of scope for this session unless the user asks to start it. Housekeeping worth flagging: `mcp-knowledge-server`'s transport is still a temporary REST stand-in for real MCP Streamable HTTP (documented, not hidden); revisit if the MCP is ever meant to serve other clients per plan §37.

### Git State
- `aloChatDue`: 9 commits after this session's final commit.

### Next Session
Whatever the user wants next — Etapa 2, or hardening/cleanup of Etapa 1 (e.g. real MCP transport, chunk-window expansion, moving `embedding-service` toward the AWS Lambda target discussed earlier).

---

## Session 16: Price/speed evaluation + optimization pass — 2026-09-02

### Summary
User (after using the live app) reported 6.89s for one question and asked for a hard evaluation of the design's price/speed before moving to Etapa 2. Gave a graded assessment using F11's real data (retrieval ~1.7% of latency, LLM ~98%) rather than a generic answer, identified 3 concrete unexploited levers, and the user asked for all 3. Implemented all 3, measured the result, and let the user pick the final model based on real comparison data rather than deciding for them.

### Feature Progress
No new F-numbered feature (this is post-Etapa-1 hardening) - but touches F06/F07's deliverables directly.

### Work Completed
- **Evaluation given**: retrieval architecture graded excellent (not a bottleneck); speed-as-configured graded C+ against the plan's stated "live conversation" future goal, with 3 concrete gaps named: (1) prompt always asked for verbose structured output, (2) system instructions weren't using the API's dedicated `system` field, (3) Haiku was never evaluated as an alternative to Sonnet.
- **Fix 1 - system/user prompt split**: `PromptBuilder` interface changed from one `build()` method to `buildSystem()` + `buildUser()`; `LlmRequest` changed from a single `prompt` field to `systemPrompt`/`userMessage`. `AnthropicLlmClient` now sends `systemPrompt` via `.systemOfTextBlockParams(...)` with `cache_control` (it's byte-identical every request - the ideal cache prefix) instead of concatenating everything into the user turn. Updated all call sites: `DefaultKnowledgeEngine`, `FakeLlmClient`, and 3 test files (`RealPromptBuilderTest`, `FakeLlmClientTest`, `DefaultKnowledgeEngineTest` - the last needed its `PromptBuilder` test doubles rewritten since the interface is no longer a single-method/lambda-able type).
- **Fix 2 - concise-by-default prompt**: `RealPromptBuilder`'s system rules now ask for 1-3 sentence answers by default, tables/lists only when the question needs them - an instruction-level bias, not a hard length cap (codex plan §15 explicitly forbids truncating a useful answer).
- **Fix 3 - Haiku vs Sonnet A/B, measured not assumed**: made the model configurable (`LLM_MODEL`, previously declared in config but never actually read by `AnthropicLlmClient` - another small gap fixed along the way). Ran the same 5 known questions three ways: original Sonnet+verbose (4.57s avg, from F11), Sonnet+concise (2.63s avg, -42%), Haiku+concise (1.91s avg, -58%, also half the price). Presented the comparison table to the user and let them choose the default rather than picking unilaterally - they chose Haiku.
- **`docs/latency-report.md`**: addendum documenting the full before/after comparison table and the reasoning.
- Full verification: backend `mvn test` 24/24 (2 new tests: brevity instruction present, system prompt stability - a caching precondition), `npm run build` clean, and the running live app switched to the final Haiku configuration and sanity-checked (200 OK) before handing back to the user.

### Files Modified
- `backend/.../model/LlmRequest.java` - system/user split.
- `backend/.../engine/PromptBuilder.java` - `buildSystem()`/`buildUser()`.
- `backend/.../prompt/RealPromptBuilder.java` - split + brevity rewrite.
- `backend/.../engine/DefaultKnowledgeEngine.java` - updated call sites (both `answer()` and `answerStream()`).
- `backend/.../llm/FakeLlmClient.java` - parses `userMessage()` now.
- `backend/.../llm/AnthropicLlmClient.java` - real `system` field + cache_control, configurable model, default changed to `claude-haiku-4-5`.
- `backend/src/main/resources/application.yml` - `LLM_MODEL` default `claude-haiku-4-5`.
- `.env`, `.env.example` - `LLM_MODEL=claude-haiku-4-5`.
- `backend/src/test/java/.../{prompt/RealPromptBuilderTest,llm/FakeLlmClientTest,engine/DefaultKnowledgeEngineTest}.java` - updated for the interface split; 2 new tests.
- `docs/latency-report.md` - addendum.

### Checkpoint Commit
Not yet committed.

### Handoff Notes
**Resume at**: user's call - Etapa 2, or further Etapa 1 hardening.
**Blockers**: None. Live app (all 5 components) currently running with the final Haiku configuration for the user to keep evaluating.

### Git State
- `aloChatDue`: 9 commits, this session's changes uncommitted.

### Next Session
Commit this optimization pass, then whatever the user wants next.

---

## Session 17: PLAN — Etapa 2 (voz en vivo) — 2026-09-03

### Summary
User approved the price/speed optimization pass (already committed) and asked for a plan for the "final stage" — Etapa 2, voice input. Unlike Etapa 1, there's no detailed codex source document for this stage, only a high-level sketch (`Microphone -> SpeechToText -> QuestionDetector -> sendQuestion(question)`), so two real architecture decisions had to be resolved with the user before a task breakdown was possible.

### Plan Overview
- **Decisions resolved**: STT = browser Web Speech API for now (behind a swappable `SpeechToTextProvider` abstraction, since the user explicitly wants a better/cheaper cloud STT later - not premature abstraction, direct instruction); trigger = push-to-talk (not automatic silence detection or continuous NLP question detection, both explicitly deferred as a much larger, more ambiguous problem).
- **Total Phases**: 5 (A-E)
- **Total Tasks**: 9
- **Estimated Effort**: ~6.5h
- **Critical Path**: F13 (STT abstraction) -> F14 (push-to-talk UI) -> F15 (permissions/errors) -> F16 (manual E2E) -> F17 (docs)
- **Flagged risk, not hidden**: this session's environment has no real microphone hardware - F16's acceptance criteria explicitly split "mechanical flow, verifiable here with Chrome's fake-media-stream flags" from "real transcription quality, the user's own hands-on test."

### Feature Finalization
- `EPCC_PLAN.md` replaced with the Etapa 2 plan (Etapa 1's plan is fully preserved in this file's own session-by-session history above, plus git commit history - not lost, just no longer the "current" plan document).
- `epcc-features.json`: added F13-F17 (tagged `"stage": "Etapa 2"` to distinguish from F00-F12's Etapa 1 features), all dependencies chained sequentially, all subtasks <=1h.
- Note: F00-F12's `planReference` anchors now point into the replaced EPCC_PLAN.md content and are stale - not fixed, since the authoritative record of what those features did is this file's own session logs plus git history, not the anchor text itself.

### Next Session
`/epcc-code F13` - SpeechToTextProvider abstraction + Web Speech implementation.

---

## Session 18: CODE F13 — 2026-09-03

### Summary
User said to start and commit after every phase without stopping until Etapa 2 is done. F13: SpeechToTextProvider abstraction + WebSpeechProvider + useSpeechToText hook, with a new Vitest test setup (web-app had none before - all prior verification was Puppeteer E2E, but this hook's state machine is cleanly unit-testable without real audio).

### Feature Progress
- F13: verified (3/3 subtasks).

### Work Completed
- `web-app/src/speech/webSpeechTypes.ts`: minimal ambient types for `window.SpeechRecognition`/`webkitSpeechRecognition` - not reliably present in TS's DOM lib, declared explicitly rather than assumed.
- `SpeechToTextProvider.ts`: the interface `MicButton`/`useSpeechToText` will depend on - the actual swap point for a future cloud STT provider.
- `WebSpeechProvider.ts`: wraps the browser API with `continuous=true`/`interimResults=true`/`lang=es-MX`; accumulates the final transcript across `onresult` events and emits it on `onend` (not on the last `onresult`, since a result can be final without being the last one under `continuous=true`).
- `useSpeechToText.ts`: idle/listening/error state machine; short-circuits to an error state without calling the provider at all when `isSupported` is false.
- **New test infra**: added `vitest`, `@testing-library/react`, `jsdom` to `web-app` (first unit tests in this module - `vite.config.ts` gained a `test` block, `package.json` gained `"test": "vitest run"`). `useSpeechToText.test.ts`: 5/5 passing against a `FakeProvider` test double (no real `SpeechRecognition` needed) - idle start, listening+interim, final-transcript-resets-and-calls-onFinal, error transition, unsupported-provider short-circuit.
- `npm run build` (tsc -b + vite build) clean - the new files aren't wired into any component yet (F14), so they don't appear in the production bundle yet, but are fully type-checked.

### Files Modified
- `web-app/src/speech/{webSpeechTypes,SpeechToTextProvider,WebSpeechProvider,useSpeechToText,useSpeechToText.test}.ts` - all new.
- `web-app/vite.config.ts` - vitest `test` config.
- `web-app/package.json` - `test` script, new devDependencies.
- `.claude/epcc-features.json` - F13 verified.

### Checkpoint Commit
Committing now (this session's instruction: commit after every phase, don't stop).

### Handoff Notes
**Resume at**: F14 (push-to-talk UI), next immediately.
**Blockers**: None.

### Next Session
F14, same session, no stopping per user instruction.

---

## Session 19: CODE F14 — 2026-09-03

### Summary
Push-to-talk UI: `MicButton` wired into `QuestionForm`, releasing submits through the exact same path typing+Ask already uses. Verified the mechanical flow (not real transcription - that's F16) in a real headless Chrome with fake-media-stream flags.

### Feature Progress
- F14: verified (3/3 subtasks).

### Work Completed
- `MicButton.tsx`: press-and-hold via `onMouseDown`/`onTouchStart`, release via `onMouseUp`/`onTouchEnd`/`onMouseLeave`. Renders `null` when unsupported (graceful degradation already built into the hook in F13). Surfaces errors via a `useEffect` calling the `onError` prop (avoids updating a parent's state during this component's render).
- `QuestionForm.tsx`: `submitIfNotBlank` now accepts an optional text override, since React state updates are async - `MicButton`'s `onTranscriptReady` couldn't just call `setQuestion()` then immediately read the (still-stale) `question` state in the same tick. This lets voice submit through the *exact* same code path as typing+Ask, per the plan's stated integration point.
- `App.tsx`: added `onMicError` wiring with a placeholder message (`No se pudo usar el micrófono (${errorCode})`) - explicitly a placeholder, F15 replaces it with a proper Spanish mapping table.
- **Scope note, not hidden**: the plan named 4 UI states including "requesting mic permission" - the Web Speech API exposes no event distinguishing "waiting for the permission prompt" from "actively listening," so both render as the same "Escuchando..." state. Building a separate 4th state would mean faking a distinction the underlying API doesn't make.
- **Verified in a real browser** (not just build): headless Chrome with `--use-fake-device-for-media-stream --use-fake-ui-for-media-stream` - idle label "🎤 Mantené para hablar" -> mousedown -> "Escuchando..." (`aria-pressed=true`) -> mouseup -> back to idle (`aria-pressed=false`), zero console errors besides the known harmless favicon 404. This confirms the mechanical flow; real transcription content is F16's job (needs a real mic, which this session's environment doesn't have).
- `npm run build` clean (36 modules now, up from 33 - the speech/MicButton files are actually wired in and bundled). `npm test`: 5/5 still passing (F13's hook tests unaffected).

### Files Modified
- `web-app/src/components/MicButton.tsx` - new.
- `web-app/src/components/QuestionForm.tsx` - `submitIfNotBlank` override param, `MicButton` wired in.
- `web-app/src/App.tsx` - `onMicError` handler (placeholder).
- `.claude/epcc-features.json` - F14 verified.

### Checkpoint Commit
Committing now.

### Handoff Notes
**Resume at**: F15 (mic permission + STT error handling), next immediately.
**Blockers**: None.

### Next Session
F15, same session, no stopping.

---

## Session 20: CODE F15 — 2026-09-03

### Summary
Mic permission + STT error handling: real Spanish error-code mapping replacing F14's placeholder, plus a scoped improvement - filtering out "silent" error codes (no-speech, aborted) that shouldn't interrupt the user with a red banner.

### Feature Progress
- F15: verified (1/1 subtask).

### Work Completed
- `speech/errorMessages.ts`: `speechErrorMessageFor(errorCode)` maps the Web Speech API's real error codes (`not-allowed`, `service-not-allowed`, `audio-capture`, `network`, `language-not-supported`, plus this project's own `not-supported`) to friendly Spanish text, generic fallback for anything else - same pattern as `ApiClient.ts`'s `ApiError` handling.
- `MicButton.tsx`: added `SILENT_ERROR_CODES` (`no-speech`, `aborted`) - both fire naturally during normal use (release without speaking; browser-internal cleanup on a new session start) and aren't real failures, so they don't call `onError` at all rather than showing a jarring error banner for expected behavior.
- **Testability fix along the way**: `MicButton` hardcoded `new WebSpeechProvider()` internally, making it untestable without mocking a module. Added an optional `provider` prop (defaults to `WebSpeechProvider`) - same dependency-injection pattern already used everywhere else in this codebase (backend constructor injection).
- `App.tsx`: `handleMicError` now calls `speechErrorMessageFor` instead of F14's placeholder string.
- **Tests**: `MicButton.test.tsx` (5 new: unsupported renders nothing, submits final transcript, empty transcript not submitted, silent codes don't call onError [no-speech, aborted], real failures do call onError with the code, listening label + live interim transcript shown) + `errorMessages.test.ts` (4 new). web-app total: 16/16 passing. `npm run build` clean.

### Files Modified
- `web-app/src/speech/errorMessages.ts`, `errorMessages.test.ts` - new.
- `web-app/src/components/MicButton.tsx` - silent-error filtering, injectable provider.
- `web-app/src/components/MicButton.test.tsx` - new.
- `web-app/src/App.tsx` - real error mapping wired in.
- `.claude/epcc-features.json` - F15 verified.

### Checkpoint Commit
Committing now.

### Handoff Notes
**Resume at**: F16 (manual E2E verification - the one that needs the user's real microphone).
**Blockers**: None for the mechanical-flow part; real transcription-quality verification needs the user.

### Next Session
F16, same session, no stopping.

---

## Session 21: CODE F16 — 2026-09-03

### Summary
Manual E2E verification. Went further than the plan's minimum ("mechanical flow only, hand off real transcription to the user") by finding a way to exercise the *entire* real code path without physical microphone hardware: mocked only `window.SpeechRecognition` itself (the actual browser API boundary), leaving every line of this project's own code - `WebSpeechProvider`, `MicButton`, `QuestionForm`, `App.tsx` - running for real against the real live backend/MCP/OpenSearch/Claude Haiku pipeline.

### Feature Progress
- F16: verified (1/1 subtask).

### Work Completed
- Explored actually synthesizing real speech audio first (checked for `espeak-ng`/`festival`/similar CLI TTS to feed Chrome's `--use-file-for-fake-audio-capture`) - only found library/daemon components (`libespeak-ng.so`, `speech-dispatcher`), no usable CLI binary, and building a ctypes wrapper to call the C library directly was judged too fragile/high-effort for the payoff. Abandoned that path rather than sinking more time into it.
- **Chose a more targeted approach instead**: injected a scripted mock of `window.SpeechRecognition` via Puppeteer's `page.evaluateOnNewDocument` (runs before React mounts) - the mock fires the exact same event shape the real API does (an interim result, then a final result, then `onend`), so `WebSpeechProvider`'s actual parsing/accumulation code runs unmodified. Only the true browser-internal boundary (microphone hardware -> audio -> Google's STT inference) is substituted.
- **Result**: a simulated spoken question ("¿Cómo se factura una orden?") flowed through the real `WebSpeechProvider` → real `MicButton` → real `QuestionForm` (auto-submit-on-release) → real `App.tsx` state machine → real backend → real MCP → real OpenSearch → real Claude Haiku streaming → a genuinely correct, grounded answer about the invoicing process. Live interim transcript ("¿cómo se") visibly rendered mid-recognition, proving the streaming-transcript UX works too. Zero console errors besides the known harmless favicon 404.
- **What this does NOT prove**: whether real speech, spoken by the user into a real microphone, gets transcribed accurately by Chrome/Google's STT for this domain's Spanish (Finkok/invoicing terminology, accents, background noise). That remains explicitly the user's own test, per `EPCC_PLAN.md`'s risk table - not something this session's environment can certify.

### Files Modified
- `.claude/epcc-features.json` - F16 verified.
- (no application code changed - this was a verification-only session)

### Checkpoint Commit
Committing now (tracking-only change).

### Handoff Notes
**Resume at**: F17 (docs update), next immediately - the last feature in Etapa 2.
**Blockers**: None for the mechanical/integration proof. Real-microphone verification remains the user's own next step, independent of F17.

### Next Session
F17, same session, no stopping - closes out Etapa 2.

---

## Session 22: CODE F17 — Etapa 2 complete — 2026-09-03

### Summary
Final feature of Etapa 2. Updated `README.md` and `docs/local-run.md` for voice input. **All 5 Etapa 2 features (F13-F17) are verified — 18/18 features across both etapas.**

### Feature Progress
- F17: verified (1/1 subtask). **Etapa 2 complete.**

### Work Completed
- `README.md`: architecture diagram now shows the voice input path; intro reframed to cover both etapas (was "Etapa 1" title, now just the project name with an Etapa 1/Etapa 2 summary); browser/mic-permission requirement added to "Running it locally"; "What's real vs. stubbed" gained two voice-specific entries (Web Speech API as a placeholder STT choice behind a swappable interface, real-transcription-quality not yet verified in this environment); "Out of scope" broadened to cover automatic question detection, multi-speaker capture, cloud STT.
- `docs/local-run.md`: step 6 now documents holding the mic button as an alternative to typing, with the Chrome/Edge + permission requirement and a note that speech goes through Google's servers (how Chrome's implementation works) as a placeholder, not final, choice. New "Web app test suite" section (`npm test`, no infra/mic needed). Two new troubleshooting entries (mic button not rendering, permission denied).

### Files Modified
- `README.md`, `docs/local-run.md` - updated for voice input.
- `.claude/epcc-features.json` - F17 verified.

### Checkpoint Commit
Committing now - closes out Etapa 2.

### Etapa 2 summary (F13-F17)
- **F13**: `SpeechToTextProvider` abstraction + `WebSpeechProvider` + `useSpeechToText` hook. First unit tests added to `web-app` (Vitest + Testing Library).
- **F14**: `MicButton` push-to-talk UI, wired into `QuestionForm`'s existing submit path unchanged. Verified mechanically in real headless Chrome with fake-media-stream flags.
- **F15**: Spanish error-code mapping (`speechErrorMessageFor`) + silent-error filtering (no-speech/aborted don't interrupt the user). Testability fix: `MicButton` gained an injectable `provider` prop.
- **F16**: Full voice-to-answer E2E proof via a scripted mock of `window.SpeechRecognition` (not a full audio pipeline) - every line of this project's own code ran for real against the live backend/MCP/OpenSearch/Claude Haiku stack. Real-microphone transcription quality explicitly left to the user.
- **F17**: Docs.

**Total real gaps found and fixed across Etapa 2**: none required backend changes (as designed - `backend/`, `mcp-knowledge-server/`, `embedding-service/` were never touched this stage), confirming the plan's central premise (voice reduces to producing a `question` string) held up in practice, not just in theory.

### Handoff Notes
**Etapa 2 is done.** Next real milestone per the original codex plan's own framing would be whatever comes after voice input (not specified anywhere in the source material - genuinely open). Also still outstanding from Etapa 1's hardening list: real MCP Streamable HTTP transport, chunk-window expansion, AWS deployment for `embedding-service` (discussed earlier, not started), real-microphone verification of Etapa 2's voice input (the user's own next step).

### Next Session
Whatever the user wants next.

---

## Session 23: Post-Etapa-2 polish — mic reliability, UI redesign, local history — 2026-09-03

### Summary
User reported the mic button sometimes needed a second press, asked for an always-clickable Ask
button, a minimalist redesign with a specific brand palette + OpenAI-style typography, and a
client-only Q&A history stack. All four implemented, tested, and verified against the live app.

### Work Completed
- **Mic button reliability fix** (`web-app/src/speech/WebSpeechProvider.ts`,
  `web-app/src/speech/useSpeechToText.ts`, `web-app/src/components/MicButton.tsx`): root-caused
  via real browser instrumentation, not guesswork. The actual bug: `MicButton.handleStart` gated
  on `status === "listening"`, a React state value that only flips back to `"idle"` once the
  provider's *async* `onend`/`onFinalResult` fires - a fast release-then-repress could see a
  still-stale `"listening"` value from the *previous* press and silently no-op the new one. Fixed
  by (1) switching mouse/touch handlers to unified Pointer Events (`onPointerDown`/`onPointerUp`/
  `onPointerCancel`) so a single physical press can't double-fire via touch's synthetic mouse
  event, (2) `WebSpeechProvider.start()` now defensively nulls the stale recognition's
  `onend`/`onerror`/`onresult` and `abort()`s it before starting fresh, (3) `useSpeechToText`
  tracks a synchronous `isActiveRef` (not React state) as the real duplicate-start guard, cleared
  immediately in `stop()`, and (4) removed the stale `status`-based guards from `MicButton` itself
  entirely - the hook's ref is now the single source of truth. Verified via an instrumented
  Puppeteer script logging every pointer/recognition event with timestamps across repeated runs of
  a rapid release-then-repress; confirmed stable (was flaky before the `stop()` fix, which
  initially only cleared the ref async).
- **Ask button**: `QuestionForm.tsx` no longer disables it on an empty textarea (only on
  `disabled`/in-flight) - user asked to be able to submit whenever they choose; `submitIfNotBlank`
  already no-ops safely on blank text.
- **Minimalist redesign**: new `web-app/src/App.css`, palette exactly as specified - `#F4F1EA`
  background, `#0D0D0D` text/structure, `#4A5343` accent. className hooks added across `App.tsx`,
  `QuestionForm.tsx`, `MicButton.tsx`, `AnswerPanel.tsx`. Typography: OpenAI's own typeface
  (Söhne) is closed-license/paid, not available via Google Fonts - used **Inter** instead (closest
  open alternative in proportions/weight) via a Google Fonts `<link>` in `index.html`, with a
  distinct type scale for titles (`.app-title`: 1.75rem/600/-0.02em), subtitles (uppercase
  small-caps labels: 0.75rem/600/0.08em), and body text (1.0625rem/400/1.65 line-height).
- **Local Q&A history stack** (`web-app/src/history/useAnswerHistory.ts`,
  `web-app/src/components/AnswerHistory.tsx`): every completed answer is pushed (newest first,
  capped at 50) to `localStorage` only - never sent to the backend. Renders as a card stack below
  the answer panel with question, answer, timestamp, and a "Borrar" (clear) action. Hidden
  entirely when empty.

### Quality Gates
- `npm test` (Vitest): 22/22 passing (5 new: 1 duplicate-start regression on `useSpeechToText`, 4
  on the new `useAnswerHistory` hook - persistence, load-on-mount, clear, corrupt-JSON recovery).
- `npx tsc --noEmit`: clean.
- Real headless-Chrome (Puppeteer) verification: computed-style palette check; Ask enabled with
  empty input; single press reliably reaches `aria-pressed="true"` with cursor jitter mid-hold;
  rapid release+repress reliably reaches `listening=true` (3 consecutive stable runs); **full
  history flow against the live backend/MCP/OpenSearch/Claude Haiku stack** - asked two real
  questions, confirmed the stack grows newest-first, survives a page reload via `localStorage`,
  and "Borrar" clears both state and storage. Zero console errors besides the known harmless
  favicon 404.
- One test-script false alarm caught and corrected mid-session (not an app bug): an ad-hoc
  Puppeteer mock of `SpeechRecognition.stop()` snapshotted `this.onend` early instead of
  re-reading it at fire time, so the defensive-abort fix looked like it was failing until the mock
  was corrected to match real DOM `on*`-handler dispatch semantics (current value read at dispatch
  time, not capture time).

### Files Modified
- `web-app/src/speech/WebSpeechProvider.ts`, `web-app/src/speech/useSpeechToText.ts`,
  `web-app/src/components/MicButton.tsx` - mic reliability fix.
- `web-app/src/components/QuestionForm.tsx` - Ask button always clickable.
- `web-app/src/App.css` (new), `web-app/index.html`, `web-app/src/App.tsx`,
  `web-app/src/components/AnswerPanel.tsx` - minimalist redesign + typography.
- `web-app/src/history/useAnswerHistory.ts` (new), `web-app/src/components/AnswerHistory.tsx`
  (new), `web-app/src/App.tsx` - local Q&A history stack.
- `web-app/src/components/MicButton.test.tsx`, `web-app/src/speech/useSpeechToText.test.ts`,
  `web-app/src/history/useAnswerHistory.test.ts` (new) - test coverage for the above.

### Handoff Notes
Not tracked as new F-numbered features (ad-hoc post-Etapa-2 requests, not a formal plan) - logged
here for continuity instead. User asked to close the session here for today after this work; a
GitHub remote (`https://github.com/josegm124/aloChatDue.git`) was added and the branch pushed as
`main` per explicit instruction.

### Next Session
Whatever the user wants next.

---

## Session 24: Decoupling refactor (Fases A-E, plan externo) — 2026-09-05

### Summary
User provided a pre-written plan (`ALOCHATDUE_DECOUPLING_PLAN.md`, saved here as
`.claude/EPCC_PLAN_decoupling.md`) to split the project into single-responsibility modules
(`common/`, `services/`, `mcp/`, `web/`) mirroring the sibling `aloApp` monorepo's layout, add a
real MCP adapter (none existed - `mcp-knowledge-server` was always a REST stand-in), and prepare
each service for AWS Lambda without deploying anything. Instruction: proceed directly to
implementation, only ask if genuinely blocked. One real gap surfaced first (§6, streaming vs
Lambda, explicitly flagged by the plan itself as needing the owner's decision, not to be assumed)
- resolved with the user (Option A: Lambda Function URL + RESPONSE_STREAM for the streaming
endpoint, rest of the API via API Gateway) before Fase D. Worked on branch
`refactor/decouple-modules`, one checkpoint commit per fase, push deferred to the end per user's
explicit choice.

### Work Completed
- **Fase A**: extracted `KnowledgeChunk` (the only genuinely duplicated DTO - verified
  `RetrievedContext`/`SearchQuery` are each single-module-internal, not shared) into a new Maven
  module `common/common-knowledge`. Added a root reactor `pom.xml` (same pattern as `aloApp`:
  root = Spring Boot parent + aggregator, children point at it instead of
  `spring-boot-starter-parent` directly).
- **Fase B**: renamed `mcp-knowledge-server` -> `services/knowledge-retrieval-service` (package
  `com.meetingknowledge.mcp` -> `com.meetingknowledge.retrieval`, main class
  `McpServerApplication` -> `RetrievalServiceApplication` - the same naming confusion the plan's
  own rationale calls out, so fixed alongside the package rename even though not itemized
  separately). Moved `backend` -> `services/knowledge-backend` (artifactId only, no package
  change, per the plan).
- **Fase C**: built `mcp/knowledge-mcp` - the project's first real MCP server (Node,
  `@modelcontextprotocol/sdk`, stdio), copying `aloApp/mcp/lusha-mcp`'s exact pattern
  (`ensure_api_running` + `check_configuration` + one domain tool, `search_knowledge`). Required
  adding a `SystemController` (`GET /system/health`, `GET /system/configuration`) to
  knowledge-retrieval-service, which had no liveness endpoint at all before. Verified with a real
  MCP client (`@modelcontextprotocol/sdk` `Client` over stdio, not just read the code): lists
  exactly its 3 tools, nothing from backend/web-app.
- **Fase D** (highest-risk fase, per the plan):
  - Tarea 9: `RetrievalServiceLambdaHandler` (`aws-serverless-java-container-springboot3`) wraps
    the existing `DispatcherServlet` - compiles, ships in the jar, not exercised by any test (no
    real Lambda invocation available to test against).
  - Tarea 10: streaming-vs-Lambda decision resolved with the user (Option A) and documented in
    `services/knowledge-backend/README.md`, including a design note (a single `RESPONSE_STREAM`
    Function URL can serve both the streaming and non-streaming routes, simplifying the
    originally-considered two-mechanism split - left for whoever does the actual deployment to
    weigh).
  - Tarea 11: `embedding-service/Dockerfile.lambda` - actually built and run with Docker (not just
    written from AWS docs), which surfaced and fixed 3 real problems: `python:3.11`'s base image
    (Amazon Linux 2, glibc 2.26) has no scikit-learn wheel for that ABI and fails building it from
    source (GCC too old) - switched to `python:3.12` (Amazon Linux 2023, glibc 2.34); model
    weights weren't baked into the image (would download ~1.1GB from HuggingFace on every cold
    start) - added a build-time pre-download step; the Lambda Web Adapter conflicts with the base
    image's own Runtime Interface Client entrypoint - fixed with `ENTRYPOINT []`. Verified final
    image serves `/health` and `/embed` correctly; size 4.38GB (under the 10GB limit).
  - Tarea 12: `SecretSource`/`EnvSecretSource` extension point added to `common-knowledge`
    (matches current env-var behavior exactly), with Javadoc documenting what an AWS Secrets
    Manager/SSM implementation would need. Deliberately not wired into
    `OpenSearchKnnRepository`/`AnthropicLlmClient`'s existing `@Value(...)` reads - out of scope
    for this task.
- **Fase E**: root `README.md`, `docs/contracts.md` (new §6, "dónde vive cada contrato ahora" -
  no JSON shape changed, only Java package locations), `docs/local-run.md` (all `cd`/`mvn`/`npm`
  paths updated) all brought current. Filled one small gap the plan itself implied but never
  assigned a task number for: moved `web-app/` -> `web/knowledge-web-app/` (named in the plan's
  own target structure and in Tarea 15's README list, but no task in §4 ever did it) - verified
  `npm run build` and `npm test` unchanged after the move.

### Quality Gates
- `mvn -o clean install -DskipTests` clean after every fase.
- `mvn -o test`: 35/35 passing at the end (started at 27, +3 `SystemControllerTest`, +2
  `EnvSecretSourceTest`).
- `npm run build` + `npm test` (22/22) unchanged after the `web-app` move.
- `docker build`/`docker run` verification of `Dockerfile.lambda` (see Fase D above) - real
  containers actually started and served requests, not just a written Dockerfile.
- Real MCP client verification of `mcp/knowledge-mcp` (see Fase C above).

### Files Modified
Touches nearly every part of the repo (module moves/renames) - see the 5 checkpoint commits on
`refactor/decouple-modules` (`6c3476b` Fase A, `c2e5c09` Fase B, `9679075` Fase C, `31f430c` Fase
D, `fda0169` Fase E) for the exact diffs.

### Handoff Notes
Branch `refactor/decouple-modules`, not yet pushed (user asked to push only once everything was
done - this is that point). Not merged to `main`. Real deployment (Terraform/CDK/SAM, actual
Lambda functions, API Gateway/Function URL wiring, ECR push) is explicitly out of scope of the
plan this session followed - only preparation.

### Next Session
Whatever the user wants next - likely: push the branch, decide whether/when to merge to `main`,
or bring the restructured repo back into `aloApp` per the plan's §7 (a later, manual step the
plan explicitly says not to do yet).

---
