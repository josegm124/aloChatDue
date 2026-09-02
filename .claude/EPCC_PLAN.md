# Plan: Meeting Knowledge Assistant — Etapa 1 (MVP local RAG pipeline)

**Created**: 2026-09-02 | **Effort**: ~32h | **Complexity**: Complex

## 1. Objective
**Goal**: Local, decoupled MVP: Web App (manual question) → Spring Boot backend (`KnowledgeEngine`) → MCP client → MCP Knowledge Server → OpenSearch (`finkok-manual`) → Claude → streamed answer.
**Why**: Etapa 2 (voice) must only swap the input source (`audio → STT → question`); the KnowledgeEngine/MCP/OpenSearch/LLM layer has to be proven and stable first.
**Success**: Definition of Done from `~/Downloads/etapa-1-plan-desarrollo-codex.md` §35 — browser question → real answer grounded in `finkok-manual` chunks, streaming when supported, LLM provider swappable without touching `KnowledgeEngine`/MCP/Web App, errors handled, latency instrumented, essential tests exist.

## 2. Approach

Architecture, contracts, and phase gates are already fully specified in the governing document `~/Downloads/etapa-1-plan-desarrollo-codex.md` (referred to below as "the codex plan") — this plan maps its 12 phases into an EPCC task breakdown rather than re-deriving decisions. Its "closed" architectural decisions (§2) are constraints, not options.

**From EPCC_EXPLORE.md**:
- Stack: Java 21 + Spring Boot (backend + MCP server), React + TypeScript + Vite (web-app — no existing frontend to reuse).
- OpenSearch already running locally (Docker, index `finkok-manual`, 467 chunks, 768-dim, `faiss`/`hnsw`/`cosinesimil`), password in `~/Desktop/la-macchinna/.env` (gitignored).
- Retrieval mechanism to replicate exactly (verified against the real la-macchina source, not guessed): query text = `"query: " + question`, embedded via `SentenceTransformer("intfloat/multilingual-e5-base").encode()` (no manual normalization, no truncation override, default mean pooling), pure kNN query `{"size": k, "query": {"knn": {"embedding": {"vector": vector, "k": k}}}}`, `k=3`, no `min_score`, no filters, no chunk-window stitching.
- LLM provider: Anthropic (Claude), **no API key yet** — build `LlmClient` interface + `FakeLlmClient` first; real adapter (Phase 7) waits on the key without blocking anything else.

**Integration points**: OpenSearch container `opensearch-node` (`https://localhost:9200`); new MCP server process (`localhost:8081`, Streamable HTTP); backend as MCP client.

**Trade-offs**:
- *Retrieval parity vs. enhancement*: mirror `k=3` / no-filter / no-window-stitching exactly for Etapa 1 — the codex plan explicitly excludes "rediseño del RAG ya existente" (§3). Filters and chunk-window expansion are documented future enhancements, not built now.
- *MCP transport*: Streamable HTTP over stdio — local-friendly, cloud-portable without redesign, consumable from Spring (codex plan §10).
- *Repo layout*: single repo `aloChatDue` with `web-app/`, `backend/`, `mcp-knowledge-server/` subfolders (codex plan §4 default topology) — simplest for a one-person MVP, no cross-repo version sync.
- *Embedding runtime (Java MCP vs. Python-only model)*: **decided — Python sidecar**. `intfloat/multilingual-e5-base` runs in a small stateless FastAPI service (`embedding-service/`, own port e.g. 8082) called over internal HTTP by the Java MCP's `QueryEmbeddingProvider`. Chosen specifically for cheap AWS portability: it's the only option shaped as a pure `text → vector` function with no session state, so it maps directly to API Gateway + Lambda (via Mangum, near-identical code) later — pay per invocation, nothing idle. The MCP core itself (Java, holds the MCP session/protocol) stays a normal always-on process regardless of this choice; that part isn't Lambda-shaped either way.

## 3. Tasks

### Phase 0: Discovery closeout (~1h)
1. Write `docs/current-rag-discovery.md` from EPCC_EXPLORE.md findings (0.5h) | Deps: none | Risk: L
2. Confirm Gate 0 answered (0.5h) | Deps: 1 | Risk: L

### Phase 1: Skeleton (~4h)
3. Scaffold `backend/` (Spring Boot, Java 21, Maven): `QuestionController`, `KnowledgeEngine`, `KnowledgeRetriever`, `PromptBuilder`, `LlmClient` stubs (2h) | Deps: none | Risk: L
4. Scaffold `mcp-knowledge-server/` (Streamable HTTP): `SearchKnowledgeTool`, `KnowledgeSearchService`, `OpenSearchRepository` stubs (1.5h) | Deps: none | Risk: M — first MCP transport wiring
5. Scaffold `web-app/` (React+TS+Vite): `QuestionForm`, `AnswerPanel`, `ApiClient` (0.5h) | Deps: none | Risk: L
   **Gate 1**: all three start and compile with simulated responses.

### Phase 2: Contracts (~2h)
6. `docs/contracts.md`: Web→Backend, Backend→MCP, MCP result shape, `KnowledgeEngine`/`LlmClient` interfaces, error codes, streaming events (1.5h) | Deps: 3-5 | Risk: L
7. Serialization tests for request/response DTOs (0.5h) | Deps: 6 | Risk: L
   **Gate 2**: swapping LLM/MCP impl doesn't touch the Web↔Backend contract.

### Phase 3: MCP + OpenSearch, real integration (~6h)
8. `OpenSearchRepository`: REST client to `https://localhost:9200`, basic auth from `.env`, exact `knn` query verified in EPCC_EXPLORE.md (2h) | Deps: 4 | Risk: M — self-signed TLS handling
9a. Scaffold `embedding-service/` (Python, FastAPI, `sentence-transformers`): single `POST /embed` endpoint, `"query: " + question` → 768-dim vector, containerized (Dockerfile) (1.5h) | Deps: none | Risk: M — first cold load of the model, verify output matches expected 768-dim/cosine behavior
9b. `QueryEmbeddingProvider` (Java, MCP side): thin HTTP client calling `embedding-service` (1h) | Deps: 9a | Risk: L
10. Wire `KnowledgeSearchService`, expose `search_knowledge(question)` MCP tool (1h) | Deps: 8, 9b | Risk: L
11. Manual test against known-answer questions from `finkok-manual`, sanity-check chunk relevance/scores (0.5h) | Deps: 10 | Risk: L
    **Gate 3**: MCP answers `question → relevant chunks` standalone, no Web/LLM.

### Phase 4: MCP Client in Spring (~2h)
12. `McpKnowledgeRetriever` (timeout, error mapping, requestId propagation) (1.5h) | Deps: 10 | Risk: L
13. Integration test: Spring → MCP → real chunks (0.5h) | Deps: 12 | Risk: L
    **Gate 4**: no direct Spring→OpenSearch access, verified by test.

### Phase 5: KnowledgeEngine orchestration, no real LLM (~2h)
14. `KnowledgeEngine` + `FakeLlmClient` ("Context received: N chunks") (1h) | Deps: 12 | Risk: L
15. Integration test: `POST /api/questions` → real MCP/OpenSearch → HTTP response (1h) | Deps: 14 | Risk: L
    **Gate 5**: full path minus real LLM works end-to-end.

### Phase 6: PromptBuilder (~2h)
16. Implement per codex plan §15 (direct answer first, Spanish-aware, insufficient-context handling) (1h) | Deps: 14 | Risk: L
17. Unit tests: 1 chunk / many / 0 / large chunks / long question (1h) | Deps: 16 | Risk: L
    **Gate 6**: prompt logic provider-agnostic.

### Phase 7: Real LLM adapter (~3h) — **blocked on Anthropic API key**
18. `AnthropicLlmClient` + `LlmClientFactory` keyed off `LLM_PROVIDER` (2h) | Deps: 16, API key | Risk: M
19. E2E test: question → retrieval → prompt → Claude → grounded answer (1h) | Deps: 18 | Risk: L
    **Gate 7**: swapping `LLM_PROVIDER` touches no upstream component.

### Phase 8: Web App wiring (~2h)
20. Connect `QuestionForm`/`AnswerPanel` to `/api/questions`; idle/loading/success/error states, block double-submit (2h) | Deps: 15 (can start before 18-19 using fake answers) | Risk: L
    **Gate 8**: browser → real OpenSearch-grounded answer.

### Phase 9: Streaming (~3h)
21. `/api/questions/stream` (SSE), wire Claude streaming if supported (2h) | Deps: 19 | Risk: M
22. Web App consumes SSE, renders deltas incrementally (1h) | Deps: 21 | Risk: L
    **Gate 9**: partial text visible before generation completes.

### Phase 10: Resiliency (~1.5h)
23. Manual matrix: OpenSearch down / MCP down / bad API key / empty question / 0 chunks / long question (1.5h) | Deps: Phase 9 | Risk: L

### Phase 11: Latency measurement (~1h)
24. Instrument timestamps (codex plan §20), run known-question set, produce latency table (1h) | Deps: Phase 9 | Risk: L

### Phase 12: Final E2E + docs (~2h)
25. Full manual E2E, write `README`/`docs/local-run.md`, validate against Definition of Done §35 (2h) | Deps: all above | Risk: L

**Total**: ~32h, excluding wait time on the Anthropic API key (blocks only Tasks 18-19 and the Claude-streaming half of Task 21).

## 4. Quality Strategy
**Tests**: unit tests for `PromptBuilder` (5 cases, Task 17) and DTO serialization (Task 7); integration tests for MCP↔OpenSearch (Task 11), Spring↔MCP (Task 13), full HTTP↔MCP↔OpenSearch↔FakeLlm (Task 15), full real-LLM E2E (Task 19). The codex plan asks for "esencial" tests, not a numeric coverage target.
**Validation**: Gates 0–9 as per-phase acceptance criteria (defined in the codex plan, reused verbatim); Definition of Done checklist (§35) as final acceptance.

## 5. Risks
| Risk | Impact | Mitigation |
|------|--------|------------|
| Python sidecar (`embedding-service/`) is a 4th moving part to run locally (backend + MCP + web-app + embedding-service, plus OpenSearch) | L | Docker Compose entry alongside `la-macchinna`'s OpenSearch; single `POST /embed` contract keeps it simple to run/replace. |
| Query embedding mismatch vs. indexing (silent relevance degradation, not a crash) | M | Already mitigated — exact prefix/pooling/no-normalization convention verified against real source; Task 11 validates empirically against known-answer questions. |
| Anthropic API key unavailable | M | Doesn't block Phases 0–6, 8 (partially), 10–12; only blocks Tasks 18-19 and Claude-streaming in Task 21. |
| MCP Streamable HTTP library maturity/unfamiliarity | M | Timebox Task 4/8 as a spike; fall back to a plain internal HTTP call with an MCP-shaped contract if the library is unstable, revisit true MCP transport later (documented as a deviation if taken). |
| 12-phase scope for a single-person MVP | L | Phases are independently gated — Phase 5 (orchestration proven end-to-end minus real LLM) is a legitimate checkpoint even if later phases slip. |

**Assumptions**: OpenSearch stays as currently configured (single-node local Docker, `finkok-manual`) throughout Etapa 1 — no reindexing, no mapping changes. `k=3` / no-filter retrieval is accepted as correct for Etapa 1 parity, not re-tuned.

**Out of scope** (codex plan §3): audio/STT, question detection, auth, multi-tenant, cloud deploy, new ETL, chunk-window expansion, visual document admin.

## 6. Future Deployment Target (decided, not built in Etapa 1)
Cloud deploy is explicitly out of scope for Etapa 1 (codex plan §3), but the target is decided now so later phases aren't designed against assumptions that don't hold:
- **web-app**: Vercel — static SPA, git-push deploy, free tier covers MVP traffic, zero infra to manage. No coupling cost since it only calls the backend over a configured API URL.
- **backend / mcp-knowledge-server / embedding-service**: AWS — `embedding-service` specifically shaped as a stateless `text → vector` call to migrate cheaply to Lambda + API Gateway later (see §2 trade-offs); backend/MCP stay always-on (Fargate/EC2), not Lambda-shaped.
- Implication for local dev config (Etapa 1): keep the backend's API base URL and CORS origin as environment-driven from the start (already required by codex plan §5 — "no hardcodear hosts"), so pointing the deployed Vercel app at a deployed backend later is a config change, not a code change.
