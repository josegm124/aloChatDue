# Implementation: F07 — Real LLM adapter (Anthropic)

**Mode**: default | **Date**: 2026-09-02 | **Status**: Complete

## 1. Changes (4 files: 2 new, 1 modified, 1 pom.xml + gitignored .env)
**Created**: `AnthropicLlmClient.java`, `QuestionControllerAnthropicLiveIntegrationTest.java`.
**Modified**: `FakeLlmClient.java` (`@ConditionalOnProperty`), `backend/pom.xml` (`anthropic-java` 2.34.0).
**Not committed (by design)**: root `.env` with `LLM_PROVIDER`/`LLM_API_KEY` — gitignored, verified before writing.

## 2. Quality
**Default suite** (no infra, no key): 18/18 green, `FakeLlmClient` auto-selected.
**Real E2E, manual**: full live stack, real question → Claude answer in Spanish, direct-answer-first, correctly citing the real retrieved chunk's headers, honestly flagging context ambiguity instead of inventing.
**Real E2E, automated**: `QuestionControllerAnthropicLiveIntegrationTest` (excluded from default suite, run explicitly with `LLM_PROVIDER=anthropic`) — 1/1, asserts grounding and that it's not the fake sentinel.

## 3. Decisions
**Model**: `claude-sonnet-5` per explicit user instruction ("cheapest after Haiku") — loaded the `claude-api` skill first to confirm current pricing rather than trusting memory; Sonnet 5 ($2/$10/MTok) is confirmed the tier directly above Haiku 4.5 ($1/$5/MTok). This overrides the skill's own `claude-opus-5` default, which the skill itself says yields to an explicit user model/cost choice.
**LlmClientFactory**: implemented as Spring `@ConditionalOnProperty` on both `LlmClient` beans rather than a hand-written factory class — same effect (`LLM_PROVIDER` selects exactly one implementation), more idiomatic for Spring DI, no boilerplate.
**Secret handling**: API key never appears in any chat response text or committed file; written straight to a pre-verified-gitignored `.env`.

## 4. Handoff
**Run**: user's call — commit, then F09 (streaming) or F10 (resiliency), both now unblocked.
**Blockers**: None remaining for Etapa 1.
**TODOs**: None new.

---

## Context Used
**Planning**: EPCC_PLAN.md §Phase 7 (Gate 7)
**Skill**: `claude-api` — model IDs/pricing table, Java SDK README (client init, basic Message request pattern, `.model(String)` overload guidance for IDs without a typed constant yet)
