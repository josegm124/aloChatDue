package com.meetingknowledge.mcp.model;

/** Internal search request passed down to the OpenSearchRepository. Never exposed to MCP clients. */
public record SearchQuery(String question, float[] queryVector, int topK) {
}
