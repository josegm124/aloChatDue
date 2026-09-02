package com.meetingknowledge.backend.engine;

import com.meetingknowledge.backend.model.AnswerResponse;
import com.meetingknowledge.backend.model.LlmRequest;
import com.meetingknowledge.backend.model.RetrievedContext;
import org.springframework.stereotype.Component;

@Component
public class DefaultKnowledgeEngine implements KnowledgeEngine {

    private final KnowledgeRetriever retriever;
    private final PromptBuilder promptBuilder;
    private final LlmClient llmClient;

    public DefaultKnowledgeEngine(KnowledgeRetriever retriever, PromptBuilder promptBuilder, LlmClient llmClient) {
        this.retriever = retriever;
        this.promptBuilder = promptBuilder;
        this.llmClient = llmClient;
    }

    @Override
    public AnswerResponse answer(String question) {
        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException("question must not be blank");
        }

        RetrievedContext context = retriever.retrieve(question);
        String prompt = promptBuilder.build(question, context);
        String text = llmClient.generate(new LlmRequest(prompt)).text();
        return new AnswerResponse(text);
    }
}
