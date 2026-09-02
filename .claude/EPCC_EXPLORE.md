# Exploration: Meeting Knowledge Assistant — Etapa 1 (greenfield workspace)

**Date**: 2026-09-02 | **Scope**: Medium | **Status**: ✅ Complete

## 1. Foundation (What exists)

**Tech stack**: None yet — `~/Desktop/aloChatDue` contains only an empty `.claude/` directory. Not a git repository.

**Architecture (prescribed, not yet built)**: Defined by `~/Downloads/etapa-1-plan-desarrollo-codex.md` (Etapa 1 plan, authoritative — treat as constraints, not suggestions):

```
Web App → Spring Boot Backend → KnowledgeEngine
                                     ├── KnowledgeRetriever → MCP Client → MCP Knowledge Server → OpenSearch
                                     ├── PromptBuilder
                                     └── LlmClient → configured LLM provider
```

**Structure (target, per plan §4)**: `web-app/`, `backend/`, `mcp-knowledge-server/`, `docs/`, `.env.example` — none created yet. Fase 1 (skeleton) of the plan has not started; user explicitly deferred implementation ("solo quería la revisión por ahora").

**CLAUDE.md instructions**: None found in project root, `.claude/`, or `~/.claude/` — no CLAUDE.md exists anywhere yet for this project.

## 2. Patterns (How it's built)

No code exists yet, so no patterns to extract. The plan document prescribes the contracts the future implementation must follow:

- **KnowledgeEngine** orchestration order (plan §11): validate exactly one question → retrieve context (`KnowledgeRetriever`) → verify usefulness → build prompt (`PromptBuilder`) → call `LlmClient` → return/stream → record metrics. Must never touch OpenSearch or provider SDKs directly.
- **LlmClient** (plan §16, §2.7): `interface LlmClient { LlmResponse generate(LlmRequest request); }`, provider selected via `LLM_PROVIDER` env var, swappable without touching Controller/KnowledgeEngine/MCP/Web App. Fase 5 explicitly requires a `FakeLlmClient` stub to validate orchestration before any real provider adapter exists.
- **OpenSearchRepository** (plan §14): `interface OpenSearchRepository { List<KnowledgeChunk> semanticSearch(SearchQuery query); }` — implementation must be derived from the *actual* existing index, not invented.
- **MCP transport** (plan §10): prefer Streamable HTTP; core (`SearchKnowledgeTool → KnowledgeSearchService → OpenSearchRepository`) must stay transport-agnostic so `stdio` can be added later without moving logic.
- Invalid dependency directions are explicitly called out (plan §36): Web App/Controller must never reach OpenSearch or an LLM SDK directly; MCP must never call back into Web App/Controller.

## 3. Constraints (What limits decisions)

**Technical**:
- Suggested stack (plan §4): Java 21 LTS for backend + MCP server (Spring Boot), React + TypeScript + Vite for web-app if no existing frontend stack applies.
- Suggested local ports (only if unset elsewhere): web 5173, backend 8080, MCP 8081.
- No build/test tooling exists yet (no `pom.xml`, `package.json`, etc.) — first CODE session must scaffold these before any logic.

**Embeddings/retrieval (verified this session, live dependency)**:
- OpenSearch is already running locally (Docker container `opensearch-node`, ports 9200/9600) with index **`finkok-manual`** restored — 467 chunks, 0 errors, confirmed via `_count`.
- Mapping (source: `~/Desktop/la-macchinna/data/index_config.json`): vector field `embedding` — `knn_vector`, dimension **768**, engine `faiss`, method `hnsw`, `space_type: cosinesimil`. Text/metadata fields: `text`, `section_title`, `section_path`, `source_file`, `source_category`, `chunk_index`, `page_range`, `word_count`, `prev_chunk_id`, `next_chunk_id`, `parent_section`.
- No neural-search pipeline/deployed model exists in this OpenSearch instance (`docker-compose.yml` is vanilla single-node) → this is **Case B** of plan §2.8: the MCP server must generate query embeddings itself via a `QueryEmbeddingProvider`, using `intfloat/multilingual-e5-base` (matches the 768-dim mapping).
- **RESOLVED (verified against actual `load.py`/`search_test.py` source, via a separate Claude session on the la-macchina project — mechanism only, no code copied)**:
  - **Indexing-time text**: `"passage: " + section_path + " — " + text` (e5 convention).
  - **Query-time text**: `"query: " + query`. Nothing else prepended.
  - **Model call**: plain `SentenceTransformer(MODEL_NAME).encode(...)` — no manual pooling override (uses the model's published default, mean pooling), no manual L2 normalization (the index's `cosinesimil` space type already compensates for magnitude), no explicit token truncation (relies on the tokenizer's default `max_seq_length`).
  - **Retrieval params**: `k=3` (the `search()` default in `search_test.py`, used in all test queries). **No `min_score`/threshold** — top-k is returned unfiltered by score.
  - **Filters**: none. Search runs over the full index; `source_category` is display-only in that script, never used as a query filter.
  - **Query DSL** (pure kNN, no `bool`/`filter`/`script_score` wrapper):
    ```json
    {"size": k, "query": {"knn": {"embedding": {"vector": vector, "k": k}}}}
    ```
  - **Chunk-window expansion**: **not implemented** in the current system. `prev_chunk_id`/`next_chunk_id`/`parent_section` exist in the mapping/data but `search_test.py` never reads them to stitch neighboring chunks — it returns the raw top-k. Building window expansion in the new MCP would be **new functionality**, not a reused pattern — and the plan explicitly excludes "rediseño del RAG ya existente" (§3) and requires preserving the validated mechanism, not improving it, in Etapa 1. **Recommendation for PLAN**: mirror the current system exactly (`k=3`, no threshold, no filters, no window stitching) for Etapa 1 parity; treat window expansion as an explicit future enhancement, not default behavior.

**LLM provider**:
- Chosen for Etapa 1: **Anthropic (Claude)**.
- **No API key available yet** — user will provide it once implementation reaches the `LlmClient` adapter step (plan Fase 7). Until then, orchestration must be built/tested against `FakeLlmClient` per plan §27, which is already the plan's own prescribed order (Fase 5 before Fase 7).

**Security/config**:
- Plan requires `.env.example` only, real secrets never in git, no credentials logged.
- The OpenSearch admin password currently in use (`LaMacchinna2026!`) was invented ad hoc this session to bring the container up locally — it is not sourced from any secret store and should move into a proper `.env` (untracked) once the backend/MCP skeleton exists.

**File placement instruction (this session)**: user asked that EPCC workflow output files be kept inside `.claude/` rather than the project root — followed here and should continue for PLAN/CODE/COMMIT phases.

## 4. Reusability (What to leverage)

- `~/Desktop/la-macchinna/` (sibling repo, **outside** this workspace) is the source of truth for the OpenSearch contract per plan §14's discovery checklist (index name, mapping, vector field, dimension, auth). It contains only data + a restore script (`restore.py`) — no application/query code to reuse.
- Nothing inside `aloChatDue` itself is reusable yet — it's empty.

## 5. Handoff (What's next)

**For PLAN**: `~/Downloads/etapa-1-plan-desarrollo-codex.md` is already a complete, ordered implementation plan (12 phases / 28 steps, §39) with explicit gates and a Definition of Done (§35) — PLAN phase should map onto that sequence rather than re-deriving architecture. Recommended first target: Fase 1 (skeleton: `web-app/`, `backend/`, `mcp-knowledge-server/` scaffolds that compile with stub implementations).

**For CODE**: No existing build/test/lint tooling to follow — establish Maven/Gradle (Java 21) for backend + MCP, and Vite/npm for web-app during the skeleton phase. `LlmClient` real adapter work should stay blocked on the Anthropic API key (user will supply it later); build against `FakeLlmClient` until then.

**For COMMIT**: `aloChatDue` is not a git repository yet — initialize git before the first commit if the user wants version control (not yet confirmed).

**Gaps / open risks carried forward**:
1. ~~Query-time embedding convention unverified~~ — **RESOLVED**, see §3 above (`"query: "` prefix, mean pooling, no normalization, k=3, no threshold, no filters, pure kNN DSL).
2. Anthropic API key pending from user (blocks only Fase 7, the real `LlmClient` adapter).
3. ~~OpenSearch password is a throwaway dev value~~ — **RESOLVED**, moved to `~/Desktop/la-macchinna/.env` (gitignored).

**Status update (this session, post-exploration)**:
- `aloChatDue` is now a git repo (`git init` done, no commits yet).
- Remaining open item before Fase 3 (MCP + OpenSearch) implementation: none blocking — retrieval mechanism is fully specified above and ready to implement `QueryEmbeddingProvider` + `OpenSearchRepository` to spec.
