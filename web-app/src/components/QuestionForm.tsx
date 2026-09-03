import { FormEvent, KeyboardEvent, useState } from "react";
import { MicButton } from "./MicButton";

interface QuestionFormProps {
  disabled: boolean;
  onSubmit: (question: string) => void;
  onMicError: (errorCode: string) => void;
}

/** Enter submits, Shift+Enter inserts a newline. Submit is blocked while `disabled` (loading). */
export function QuestionForm({ disabled, onSubmit, onMicError }: QuestionFormProps) {
  const [question, setQuestion] = useState("");

  function submitIfNotBlank(textOverride?: string) {
    const text = (textOverride ?? question).trim();
    if (text === "" || disabled) return;
    onSubmit(text);
    setQuestion("");
  }

  function handleSubmit(event: FormEvent) {
    event.preventDefault();
    submitIfNotBlank();
  }

  function handleKeyDown(event: KeyboardEvent<HTMLTextAreaElement>) {
    if (event.key === "Enter" && !event.shiftKey) {
      event.preventDefault();
      submitIfNotBlank();
    }
  }

  return (
    <form onSubmit={handleSubmit}>
      <label htmlFor="question">Question</label>
      <textarea
        id="question"
        value={question}
        disabled={disabled}
        onChange={(event) => setQuestion(event.target.value)}
        onKeyDown={handleKeyDown}
      />
      <button type="submit" disabled={disabled || question.trim() === ""}>
        {disabled ? "Asking..." : "Ask"}
      </button>
      {/* Release submits directly (bypasses the textarea) - a held-and-released question goes
          straight through the same onSubmit path typing+Ask uses. */}
      <MicButton disabled={disabled} onTranscriptReady={submitIfNotBlank} onError={onMicError} />
    </form>
  );
}
