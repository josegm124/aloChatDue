package com.meetingknowledge.backend.engine;

import com.meetingknowledge.backend.model.RetrievedContext;

/** Builds the final prompt text from a question and its retrieved context. Provider-agnostic. */
public interface PromptBuilder {
    String build(String question, RetrievedContext context);
}
