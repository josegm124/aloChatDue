import { useState } from "react";
import { QuestionForm } from "./components/QuestionForm";
import { AnswerPanel } from "./components/AnswerPanel";
import { askQuestion } from "./api/ApiClient";

// Skeleton phase (F01): minimal wiring to prove the chain compiles and runs.
// Idle/loading/error states and double-submit blocking are built in F08.
export function App() {
  const [answer, setAnswer] = useState<string | null>(null);

  async function handleSubmit(question: string) {
    const result = await askQuestion(question);
    setAnswer(result);
  }

  return (
    <main>
      <h1>Meeting Knowledge Assistant</h1>
      <QuestionForm onSubmit={handleSubmit} />
      <AnswerPanel answer={answer} />
    </main>
  );
}
