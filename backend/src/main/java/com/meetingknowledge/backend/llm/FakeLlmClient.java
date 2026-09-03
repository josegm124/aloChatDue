package com.meetingknowledge.backend.llm;

import com.meetingknowledge.backend.engine.LlmClient;
import com.meetingknowledge.backend.model.LlmRequest;
import com.meetingknowledge.backend.model.LlmResponse;
import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Deterministic stand-in used to prove orchestration end-to-end before a real provider adapter
 * exists (codex plan section 27 / Phase 5). Wired by default until LLM_PROVIDER selects a real
 * client in Phase 7 (F07) — currently blocked on the Anthropic API key.
 *
 * Counts RealPromptBuilder's "[N]" chunk markers rather than requiring a dedicated debug line in
 * the prompt - this broke silently once (F06 swapped in the real prompt format, which dropped the
 * old "CHUNKS: N" line this used to look for), so it's covered by FakeLlmClientTest.
 */
@Component
public class FakeLlmClient implements LlmClient {

    private static final Pattern CHUNK_MARKER = Pattern.compile("(?m)^\\[\\d+\\]");

    @Override
    public LlmResponse generate(LlmRequest request) {
        Matcher matcher = CHUNK_MARKER.matcher(request.prompt());
        int chunkCount = 0;
        while (matcher.find()) {
            chunkCount++;
        }
        return new LlmResponse("Context received: " + chunkCount + " chunks");
    }
}
