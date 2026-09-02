interface AnswerPanelProps {
  answer: string | null;
}

export function AnswerPanel({ answer }: AnswerPanelProps) {
  return (
    <div>
      <h2>Answer</h2>
      <p>{answer ?? ""}</p>
    </div>
  );
}
