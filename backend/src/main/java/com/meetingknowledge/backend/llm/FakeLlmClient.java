package com.meetingknowledge.backend.llm;

import com.meetingknowledge.backend.engine.LlmClient;
import com.meetingknowledge.backend.model.LlmRequest;
import com.meetingknowledge.backend.model.LlmResponse;
import org.springframework.stereotype.Component;

/**
 * Deterministic stand-in used to prove orchestration end-to-end before a real provider adapter
 * exists (codex plan section 27 / Phase 5). Wired by default until LLM_PROVIDER selects a real
 * client in Phase 7 (F07) — currently blocked on the Anthropic API key.
 */
@Component
public class FakeLlmClient implements LlmClient {

    @Override
    public LlmResponse generate(LlmRequest request) {
        String chunkCount = request.prompt().lines()
                .filter(line -> line.startsWith("CHUNKS: "))
                .findFirst()
                .map(line -> line.substring("CHUNKS: ".length()))
                .orElse("0");
        return new LlmResponse("Context received: " + chunkCount + " chunks");
    }
}
