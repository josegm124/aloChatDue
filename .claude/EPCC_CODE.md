# Implementation: F08 — Web App wiring

**Mode**: default | **Date**: 2026-09-02 | **Status**: Complete (real CORS bug found and fixed)

## 1. Changes (8 files: 6 modified/new in web-app, 2 new/modified in backend)
**Created**: `backend/.../web/WebConfig.java` (CORS), `web-app/src/types.ts`.
**Modified**: `ApiClient.ts` (ApiError), `QuestionForm.tsx` (Enter-to-submit/clear-on-submit), `AnswerPanel.tsx`, `App.tsx` (state machine), `application.yml`/`.env.example` (`WEB_APP_ORIGIN`).

## 2. Quality
**Real browser verification** (not just `npm run build`): Puppeteer + headless Chrome driving the actual app against the full live stack. Confirmed: idle placeholder, Enter-to-submit, loading state with disabled button, real non-zero-chunk answer displayed, field clears + button re-enables after success, rapid double-click during loading doesn't crash and only completes once, zero console errors besides a harmless missing favicon. `npm run build` clean (tsc + vite).

## 3. Decisions
**Real bug found via browser testing that curl-based testing structurally cannot catch**: no CORS config on the backend meant Chrome blocked every cross-origin request from the web-app. Fixed with a `WebMvcConfigurer` CORS mapping, origin configurable via `WEB_APP_ORIGIN` (not hardcoded, per plan §6).
**UX addition beyond the plan's literal wording**: clearing the input field after a successful submit — serves "permitir nueva pregunta" more cleanly and fixed an awkward interaction during my own test script's double-submit check.

## 4. Handoff
**Run**: user's call — commit, then remaining plan-order work (F07/F09/F10/F11) is mostly downstream of the Anthropic API key. F10's resiliency cases not needing F07 (OpenSearch down, MCP down, empty question, 0 chunks) could start early if useful.
**Blockers**: F07 needs the API key.
**TODOs**: None new.

---

## Context Used
**Planning**: EPCC_PLAN.md §Phase 8 (Gate 8)
**Skill guidance**: `run` skill's instruction to verify UI changes in an actual browser before reporting complete — directly responsible for catching the CORS bug.
