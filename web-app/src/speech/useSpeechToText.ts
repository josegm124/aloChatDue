import { useRef, useState } from "react";
import { SpeechToTextProvider } from "./SpeechToTextProvider";

export type SpeechToTextStatus = "idle" | "listening" | "error";

/** State machine around a SpeechToTextProvider - MicButton drives this, never the provider directly. */
export function useSpeechToText(provider: SpeechToTextProvider) {
  const [status, setStatus] = useState<SpeechToTextStatus>("idle");
  const [interimTranscript, setInterimTranscript] = useState("");
  const [errorCode, setErrorCode] = useState<string | null>(null);
  const onFinalRef = useRef<((transcript: string) => void) | null>(null);

  function start(onFinal: (transcript: string) => void) {
    if (!provider.isSupported) {
      setStatus("error");
      setErrorCode("not-supported");
      return;
    }

    onFinalRef.current = onFinal;
    setStatus("listening");
    setErrorCode(null);
    setInterimTranscript("");

    provider.start({
      onInterimResult: (transcript) => setInterimTranscript(transcript),
      onFinalResult: (transcript) => {
        setStatus("idle");
        setInterimTranscript("");
        onFinalRef.current?.(transcript);
      },
      onError: (code) => {
        setStatus("error");
        setErrorCode(code);
      },
    });
  }

  function stop() {
    provider.stop();
  }

  return {
    status,
    interimTranscript,
    errorCode,
    isSupported: provider.isSupported,
    start,
    stop,
  };
}
