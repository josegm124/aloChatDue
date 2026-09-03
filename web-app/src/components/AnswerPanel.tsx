import { QuestionStatus } from "../types";

interface AnswerPanelProps {
  status: QuestionStatus;
  answer: string | null;
  error: string | null;
}

export function AnswerPanel({ status, answer, error }: AnswerPanelProps) {
  return (
    <div>
      <h2>Answer</h2>
      {status === "loading" && <p>Pensando...</p>}
      {status === "error" && <p role="alert">{error}</p>}
      {status === "idle" && !answer && <p>Escribí una pregunta para empezar.</p>}
      {/* The last answer stays visible through a later question's loading/error state. */}
      {answer && <p>{answer}</p>}
    </div>
  );
}
