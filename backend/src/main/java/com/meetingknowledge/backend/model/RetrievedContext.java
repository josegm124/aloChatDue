package com.meetingknowledge.backend.model;

import java.util.List;

/** Context assembled from the MCP's search_knowledge result for one question. */
public record RetrievedContext(List<KnowledgeChunk> chunks) {

    public boolean isEmpty() {
        return chunks == null || chunks.isEmpty();
    }
}
