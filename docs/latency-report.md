# Latency Report — Etapa 1

Measured against the live stack (opensearch-node + embedding-service in Docker, mcp-knowledge-server + backend via `mvn spring-boot:run`, `LLM_PROVIDER=anthropic`/`claude-sonnet-5`), via `POST /api/questions/stream`, using the timestamps instrumented in F11 (codex plan §20/21: `requestId` propagated Web → Backend → MCP via SLF4J MDC, correlating log lines across both JVM processes). One warm-up request was run first and discarded (standard practice — excludes JIT/connection-pool cold-start skew); the 5 results below are the measured set.

## Known-question set

| # | Question | Embedding (ms) | OpenSearch (ms) | MCP total (ms) | LLM time-to-first-token (ms) | LLM total (ms) | End-to-end (ms) |
|---|---|---:|---:|---:|---:|---:|---:|
| 1 | ¿Qué cabeceras requiere el login? | 46 | 23 | 76 | 1770 | 4986 | 5063 |
| 2 | ¿Cómo se crea una orden? | 54 | 28 | 88 | 908 | 2137 | 2227 |
| 3 | ¿Qué códigos de error existen? | 46 | 25 | 77 | 2539 | 5176 | 5257 |
| 4 | ¿Qué campos requiere el body de autenticación? | 47 | 23 | 75 | 677 | 1689 | 1767 |
| 5 | ¿Cómo se factura una orden? | 46 | 24 | 76 | 2867 | 8460 | 8538 |
| **avg** | | **47.8** | **24.6** | **78.4** | **1752.2** | **4489.6** | **4570.4** |

("MCP total" = the backend's own measured round-trip to the MCP, i.e. `mcp_start`→`mcp_end` in `McpKnowledgeRetriever` — it's ~6ms above embedding+OpenSearch combined, which is the two extra network hops (backend→MCP, MCP→embedding-service) plus JSON (de)serialization.)

## Where the time goes

- **Retrieval (embedding + OpenSearch + MCP overhead) is ~78ms average — about 1.7% of end-to-end latency.** OpenSearch's `knn` query and the embedding-service call are both consistently fast and low-variance (23-28ms and 46-54ms respectively across all 5 runs).
- **The LLM dominates**: ~4.49s average total generation time, ~4.4s of that (98%) happening *after* retrieval already returned. Time-to-first-token averages 1.75s and varies the most (677ms–2.87s) — this tracks with answer complexity/length more than anything else observed (question 5, the longest generated answer, also has the slowest end-to-end at 8.5s; question 4, a short factual answer, is the fastest at 1.8s).
- **Practical implication for a future "live conversation" goal** (codex plan §20's stated motivation): streaming's time-to-first-token (~1.75s avg) is the number that actually matters for perceived responsiveness, not total generation time — the user starts reading well before the full answer is done. Retrieval being ~78ms means it's not a target for optimization; if latency work happens later, it belongs entirely on the LLM side (model/effort choice, prompt length, `max_tokens`).

## Method notes

- All 5 requests used `/api/questions/stream` so `llm_first_token` could be captured — the fallback single-delta path (F09) doesn't produce a meaningful `llm_first_token` distinct from `llm_end` when the provider doesn't support streaming, which is why this table specifically exercises the real streaming path.
- No optimization was attempted per codex plan §33 ("No optimizar antes de obtener estos datos" — this report *is* obtaining them, first).
