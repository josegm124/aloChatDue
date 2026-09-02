package com.meetingknowledge.backend.retriever;

import com.meetingknowledge.backend.engine.KnowledgeRetriever;
import com.meetingknowledge.backend.model.RetrievedContext;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Skeleton-phase placeholder. Returns a simulated chunk so the full chain is exercisable
 * before the MCP exists. Replaced by McpKnowledgeRetriever in Phase 4 (F04) — no other
 * component should need to change when that happens.
 */
@Component
public class StubKnowledgeRetriever implements KnowledgeRetriever {

    @Override
    public RetrievedContext retrieve(String question) {
        return new RetrievedContext(List.of());
    }
}
