package com.meetingknowledge.backend.web;

import com.meetingknowledge.backend.engine.AnswerStreamListener;
import com.meetingknowledge.backend.engine.KnowledgeEngine;
import com.meetingknowledge.backend.engine.StreamingKnowledgeEngine;
import com.meetingknowledge.backend.model.AnswerResponse;
import com.meetingknowledge.backend.model.QuestionRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;

/** Web to Backend contract (codex plan section 7/8). No RAG logic lives here. */
@RestController
public class QuestionController {

    private static final long STREAM_TIMEOUT_MS = 60_000L;

    private final KnowledgeEngine knowledgeEngine;
    private final StreamingKnowledgeEngine streamingKnowledgeEngine;

    public QuestionController(KnowledgeEngine knowledgeEngine, StreamingKnowledgeEngine streamingKnowledgeEngine) {
        this.knowledgeEngine = knowledgeEngine;
        this.streamingKnowledgeEngine = streamingKnowledgeEngine;
    }

    @PostMapping("/api/questions")
    public AnswerResponse ask(@RequestBody QuestionRequest request) {
        requireNonBlank(request);
        return knowledgeEngine.answer(request.question());
    }

    /** codex plan section 8: start -> delta* -> done, or an error event instead of done. */
    @PostMapping(value = "/api/questions/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter askStream(@RequestBody QuestionRequest request) {
        requireNonBlank(request);

        SseEmitter emitter = new SseEmitter(STREAM_TIMEOUT_MS);
        new Thread(() -> runStream(request.question(), emitter), "answer-stream").start();
        return emitter;
    }

    private void runStream(String question, SseEmitter emitter) {
        try {
            emitter.send(SseEmitter.event().name("start").data(""));
        } catch (IOException e) {
            emitter.completeWithError(e);
            return;
        }

        streamingKnowledgeEngine.answerStream(question, new AnswerStreamListener() {
            @Override
            public void onDelta(String textDelta) {
                try {
                    emitter.send(SseEmitter.event().name("delta").data(textDelta));
                } catch (IOException e) {
                    emitter.completeWithError(e);
                }
            }

            @Override
            public void onComplete() {
                try {
                    emitter.send(SseEmitter.event().name("done").data(""));
                    emitter.complete();
                } catch (IOException e) {
                    emitter.completeWithError(e);
                }
            }

            @Override
            public void onError(Throwable error) {
                try {
                    emitter.send(SseEmitter.event().name("error").data(ErrorMessages.forError(error)));
                } catch (IOException ignored) {
                    // client already gone - fall through to complete the emitter below regardless
                }
                emitter.completeWithError(error);
            }
        });
    }

    private void requireNonBlank(QuestionRequest request) {
        if (request.question() == null || request.question().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "question must not be blank");
        }
    }
}
