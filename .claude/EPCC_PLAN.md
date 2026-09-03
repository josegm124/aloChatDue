# Plan: Etapa 2 — Voz en vivo (push-to-talk)

**Created**: 2026-09-03 | **Effort**: ~6.5h | **Complexity**: Medium

## 1. Objective
**Goal**: Add voice input to the Web App — hold a button, speak a question, release, get the same streamed answer Etapa 1 already produces from typed questions.
**Why**: Per the original plan's own framing (etapa-1-plan-desarrollo-codex.md §38/§42), voice is meant to reduce to "producing a clean `question` string" and handing it to the exact same `sendQuestion(question)` path — proving that reduction is the whole point of this stage.
**Success**: Press-and-hold a mic button, speak in Spanish, release — the transcribed text appears, submits through the existing pipeline unchanged, and the streamed answer renders exactly as it does today for typed input. Zero changes to `backend/`, `mcp-knowledge-server/`, `embedding-service/`, or any Etapa 1 contract.

## 2. Approach

**Unlike Etapa 1, there is no detailed source document for this stage** — only the high-level sketch (`Microphone → SpeechToText → QuestionDetector → sendQuestion(question)`). Two architecture decisions were needed before task breakdown was possible, resolved with the user:
- **STT**: browser-native `SpeechRecognition` (Web Speech API) for now — zero new backend surface, zero cost, real-time interim results built in. Explicitly **not** the final choice — the user wants a cheaper/better cloud STT swapped in later, so this is built behind an abstraction (`SpeechToTextProvider`), the same pattern `LlmClient` already uses on the backend for provider-swappability.
- **Trigger**: push-to-talk (hold button, speak, release) — not automatic silence detection or continuous NLP-based question detection. This keeps Etapa 2 at parity with Etapa 1's "one question per request" model (§2.1 of the codex plan), just changing *how* the string is produced. Continuous/automatic detection is explicitly out of scope (flagged as a much larger, more ambiguous problem — likely an Etapa 3 concern, not decided here).

**Integration point**: entirely inside `web-app/`. The mic button transcribes speech into the exact same `question` state `QuestionForm` already manages, then calls the existing `handleSubmit` → `askQuestionStream` — nothing downstream of that changes.

**Trade-offs**:
- *Web Speech API vs. cloud STT*: chosen for zero backend work and zero cost now, at the cost of Chrome/Edge-only support and audio going through Google's servers (how the browser API works internally) — acceptable for an MVP demo, revisit when quality/browser-coverage matters.
- *Abstraction now vs. later*: building `SpeechToTextProvider` as a swappable interface today, even though only one implementation exists, is explicit user intent ("con miras para el futuro de usar uno mejor") — not premature abstraction on my own judgment.
- *Push-to-talk vs. automatic detection*: push-to-talk is deterministic and testable; automatic detection is deferred as a distinct, much harder problem.

## 3. Tasks

### Phase A: STT abstraction + Web Speech provider (~2h)
1. `SpeechToTextProvider` interface + `useSpeechToText` hook wrapping `window.SpeechRecognition`/`webkitSpeechRecognition` (`start`/`stop`, interim/final transcript callbacks, error callback) (1h) | Deps: none | Risk: L
2. Feature-detection + graceful degradation (hide/disable mic button when the browser doesn't support it, text input still works) (0.5h) | Deps: Task 1 | Risk: L
3. Unit test the hook's state machine (idle/listening/error) against a mocked `SpeechRecognition` (0.5h) | Deps: Task 1 | Risk: L

### Phase B: Push-to-talk UI (~2h)
4. `MicButton` component: press-and-hold starts listening, release/mouse-leave stops (1h) | Deps: Task 1 | Risk: M — touch vs. mouse event edge cases
5. Wire the final transcript into `QuestionForm`'s existing question state and reuse the existing submit path unchanged (0.5h) | Deps: Task 4 | Risk: L
6. Visual states: idle / requesting mic permission / listening (live interim transcript) / error (0.5h) | Deps: Task 4 | Risk: L

### Phase C: Permissions + error handling (~1h)
7. Handle mic permission denial, "no speech detected", and browser API network errors — map to friendly Spanish messages, same pattern as `ApiClient.ts`'s existing `ApiError` handling (1h) | Deps: Task 4 | Risk: M — exact error event shapes vary by Chrome version

### Phase D: Manual E2E verification (~1h)
8. Real end-to-end test: hold mic, speak a real question, confirm it flows through the unchanged Etapa 1 pipeline to a streamed answer (1h) | Deps: Phase B, C | Risk: **H** — this session's environment has no real microphone hardware; the mechanical flow (permission prompt, start/stop, error paths) can be verified here with Chrome's fake-media-stream flags, but real speech transcription accuracy needs the user's own machine

### Phase E: Docs (~0.5h)
9. Update `README.md`/`docs/local-run.md`: browser requirement (Chrome/Edge), mic permission needed, note the STT swap point for future work (0.5h) | Deps: none | Risk: L

**Total**: ~6.5h

## 4. Quality Strategy
**Tests**: unit test for the `useSpeechToText` hook's state machine (mocked browser API, no real audio needed). `MicButton`'s press/release wiring testable the same way (mock the hook).
**Validation**: Gate is the same shape as Etapa 1's Gate 8/9 — from the browser, hold-to-talk produces a real streamed answer. Given this session can't test real transcription (no mic hardware here), final validation of transcription *quality* is the user's own hands-on test, not something I can certify from this environment.

## 5. Risks
| Risk | Impact | Mitigation |
|------|--------|------------|
| No real microphone in this dev session to verify actual speech-to-text | H | Build and verify the mechanical flow (permissions, start/stop, error states) with Chrome's fake-media-stream flags; hand off real transcription-quality testing to the user on their own machine |
| Web Speech API is Chrome/Edge-only | M | Feature-detect and degrade gracefully (Task 2) — typed input keeps working everywhere regardless |
| Requires a secure context (HTTPS or localhost) | L | Local dev is `localhost` (fine); note for the earlier-discussed Vercel deployment (already HTTPS by default, not a blocker) |
| Browser STT quality on domain-specific Spanish (Finkok/invoicing terms) may be poor | M | Set `lang=es-MX` explicitly; this is precisely why the user wants a future cloud-STT swap — not something to over-fix now |

**Assumptions**: The existing `askQuestionStream`/`QuestionForm` submit path needs no changes — voice input only needs to produce a `question` string and hand it to what already exists.

**Out of scope**: automatic/continuous question detection, multi-speaker meeting audio capture, cloud STT implementation (the abstraction is built now, the second provider is not).
