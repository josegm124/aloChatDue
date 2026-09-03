import { QuestionStatus } from "../types";

interface AnswerPanelProps {
  status: QuestionStatus;
  answer: string | null;
  streamingText: string;
  error: string | null;
}

export function AnswerPanel({ status, answer, streamingText, error }: AnswerPanelProps) {
  return (
    <div>
      <h2>Answer</h2>
      {status === "loading" && <p>Pensando...</p>}
      {status === "error" && <p role="alert">{error}</p>}
      {status === "idle" && !answer && <p>Escribí una pregunta para empezar.</p>}
      {/* Partial text as it streams in - Gate 9: visible before generation fully completes. */}
      {status === "streaming" && <p>{streamingText}</p>}
      {/* The last completed answer stays visible through a later question's loading/error state. */}
      {status !== "streaming" && answer && <p>{answer}</p>}
    </div>
  );
}
