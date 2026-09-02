package com.meetingknowledge.backend.prompt;

import com.meetingknowledge.backend.engine.PromptBuilder;
import com.meetingknowledge.backend.model.RetrievedContext;
import org.springframework.stereotype.Component;

/**
 * Skeleton-phase placeholder. Replaced by the real prompt template (codex plan section 15)
 * in Phase 6 (F06).
 */
@Component
public class StubPromptBuilder implements PromptBuilder {

    @Override
    public String build(String question, RetrievedContext context) {
        return "QUESTION: " + question + "\nCHUNKS: " + context.chunks().size();
    }
}
