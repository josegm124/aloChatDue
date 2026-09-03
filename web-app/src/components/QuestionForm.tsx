import { FormEvent, KeyboardEvent, useState } from "react";

interface QuestionFormProps {
  disabled: boolean;
  onSubmit: (question: string) => void;
}

/** Enter submits, Shift+Enter inserts a newline. Submit is blocked while `disabled` (loading). */
export function QuestionForm({ disabled, onSubmit }: QuestionFormProps) {
  const [question, setQuestion] = useState("");

  function submitIfNotBlank() {
    const trimmed = question.trim();
    if (trimmed === "" || disabled) return;
    onSubmit(trimmed);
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
    </form>
  );
}
