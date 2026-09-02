package com.meetingknowledge.mcp.model;

import java.util.Map;

/** search_knowledge tool result item (codex plan section 9). */
public record KnowledgeChunk(
        String id,
        String text,
        Double score,
        String source,
        String document,
        Map<String, Object> metadata
) {
}
