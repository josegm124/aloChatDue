package com.meetingknowledge.backend.model;

import java.util.Map;

/** A single retrieved chunk, as returned by the MCP search_knowledge tool. */
public record KnowledgeChunk(
        String id,
        String text,
        Double score,
        String source,
        String document,
        Map<String, Object> metadata
) {
}
