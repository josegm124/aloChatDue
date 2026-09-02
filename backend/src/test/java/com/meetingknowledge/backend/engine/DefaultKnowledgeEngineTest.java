package com.meetingknowledge.backend.engine;

import com.meetingknowledge.backend.model.AnswerResponse;
import com.meetingknowledge.backend.model.LlmRequest;
import com.meetingknowledge.backend.model.LlmResponse;
import com.meetingknowledge.backend.model.RetrievedContext;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DefaultKnowledgeEngineTest {

    @Test
    void answersUsingRetrievedContextAndPrompt() {
        KnowledgeRetriever retriever = question -> new RetrievedContext(List.of());
        PromptBuilder promptBuilder = (question, context) -> "PROMPT:" + question;
        LlmClient llmClient = request -> new LlmResponse("ANSWER for " + request.prompt());

        KnowledgeEngine engine = new DefaultKnowledgeEngine(retriever, promptBuilder, llmClient);

        AnswerResponse response = engine.answer("What happened?");

        assertEquals("ANSWER for PROMPT:What happened?", response.answer());
    }

    @Test
    void rejectsBlankQuestion() {
        KnowledgeRetriever retriever = question -> new RetrievedContext(List.of());
        PromptBuilder promptBuilder = (question, context) -> "";
        LlmClient llmClient = request -> new LlmResponse("");

        KnowledgeEngine engine = new DefaultKnowledgeEngine(retriever, promptBuilder, llmClient);

        assertThrows(IllegalArgumentException.class, () -> engine.answer("   "));
    }
}
