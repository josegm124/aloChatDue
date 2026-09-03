import { useState } from "react";
import { QuestionForm } from "./components/QuestionForm";
import { AnswerPanel } from "./components/AnswerPanel";
import { askQuestion, ApiError } from "./api/ApiClient";
import { QuestionStatus } from "./types";

function errorMessageFor(err: unknown): string {
  if (err instanceof ApiError) {
    if (err.status === 0) return "No se pudo conectar con el servidor.";
    if (err.status === 400) return "La pregunta no es válida.";
    if (err.status === 503) return "No fue posible consultar la base de conocimiento.";
    if (err.status === 502) return "El proveedor de respuestas falló.";
  }
  return "Ocurrió un error inesperado. Intentá de nuevo.";
}

export function App() {
  const [status, setStatus] = useState<QuestionStatus>("idle");
  const [answer, setAnswer] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  async function handleSubmit(question: string) {
    // status !== "idle"/"success"/"error" (i.e. "loading") blocks QuestionForm's submit already;
    // this guard is a second line of defense against accidental concurrent submits.
    if (status === "loading") return;

    setStatus("loading");
    setError(null);
    try {
      const result = await askQuestion(question);
      setAnswer(result);
      setStatus("success");
    } catch (err) {
      setError(errorMessageFor(err));
      setStatus("error");
    }
  }

  return (
    <main>
      <h1>Meeting Knowledge Assistant</h1>
      <QuestionForm disabled={status === "loading"} onSubmit={handleSubmit} />
      <AnswerPanel status={status} answer={answer} error={error} />
    </main>
  );
}
