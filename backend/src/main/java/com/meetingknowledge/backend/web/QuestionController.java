package com.meetingknowledge.backend.web;

import com.meetingknowledge.backend.engine.KnowledgeEngine;
import com.meetingknowledge.backend.model.AnswerResponse;
import com.meetingknowledge.backend.model.QuestionRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Web to Backend contract (codex plan section 7). No RAG logic lives here. */
@RestController
public class QuestionController {

    private final KnowledgeEngine knowledgeEngine;

    public QuestionController(KnowledgeEngine knowledgeEngine) {
        this.knowledgeEngine = knowledgeEngine;
    }

    @PostMapping("/api/questions")
    public AnswerResponse ask(@RequestBody QuestionRequest request) {
        if (request.question() == null || request.question().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "question must not be blank");
        }
        return knowledgeEngine.answer(request.question());
    }
}
