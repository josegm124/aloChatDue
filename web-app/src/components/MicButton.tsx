import { useEffect, useMemo } from "react";
import { useSpeechToText } from "../speech/useSpeechToText";
import { WebSpeechProvider } from "../speech/WebSpeechProvider";
import type { SpeechToTextProvider } from "../speech/SpeechToTextProvider";

interface MicButtonProps {
  disabled: boolean;
  onTranscriptReady: (transcript: string) => void;
  onError: (errorCode: string) => void;
  /** Injectable for tests (a fake provider, no real SpeechRecognition needed) - defaults to WebSpeechProvider. */
  provider?: SpeechToTextProvider;
}

/**
 * Errors that don't warrant interrupting the user: "no-speech" fires naturally if they release
 * without saying anything (or on some browsers' internal silence timeout while still holding the
 * button), "aborted" fires on the browser's own cleanup when a new session starts before the last
 * one settled. Neither is a real failure worth a red error banner.
 */
const SILENT_ERROR_CODES = new Set(["no-speech", "aborted"]);

/**
 * Push-to-talk: hold to start listening, release (mouseup/touchend/mouseleave) to stop and
 * submit whatever was transcribed. Renders nothing when the browser doesn't support
 * SpeechRecognition - typed input in QuestionForm keeps working regardless (F13's graceful
 * degradation).
 *
 * The Web Speech API has no event distinguishing "waiting for the mic permission prompt" from
 * "actively listening" - both render as the same "Escuchando..." state here, which is honest
 * about what the underlying API actually exposes rather than faking a fourth state.
 */
export function MicButton({ disabled, onTranscriptReady, onError, provider: injectedProvider }: MicButtonProps) {
  const defaultProvider = useMemo(() => new WebSpeechProvider(), []);
  const provider = injectedProvider ?? defaultProvider;
  const { status, interimTranscript, errorCode, isSupported, start, stop } = useSpeechToText(provider);

  useEffect(() => {
    if (status === "error" && errorCode && !SILENT_ERROR_CODES.has(errorCode)) {
      onError(errorCode);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [status, errorCode]);

  if (!isSupported) {
    return null;
  }

  function handleStart() {
    if (disabled || status === "listening") return;
    start((transcript) => {
      if (transcript !== "") {
        onTranscriptReady(transcript);
      }
    });
  }

  function handleStop() {
    if (status === "listening") stop();
  }

  return (
    <div>
      <button
        type="button"
        disabled={disabled}
        aria-pressed={status === "listening"}
        onMouseDown={handleStart}
        onMouseUp={handleStop}
        onMouseLeave={handleStop}
        onTouchStart={handleStart}
        onTouchEnd={handleStop}
      >
        {status === "listening" ? "Escuchando..." : "🎤 Mantené para hablar"}
      </button>
      {status === "listening" && interimTranscript && <p>{interimTranscript}</p>}
    </div>
  );
}
