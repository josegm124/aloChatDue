import { FormEvent, useState } from "react";

interface QuestionFormProps {
  onSubmit: (question: string) => void;
}

export function QuestionForm({ onSubmit }: QuestionFormProps) {
  const [question, setQuestion] = useState("");

  function handleSubmit(event: FormEvent) {
    event.preventDefault();
    if (question.trim() === "") return;
    onSubmit(question);
  }

  return (
    <form onSubmit={handleSubmit}>
      <label htmlFor="question">Question</label>
      <textarea
        id="question"
        value={question}
        onChange={(event) => setQuestion(event.target.value)}
      />
      <button type="submit">Ask</button>
    </form>
  );
}
