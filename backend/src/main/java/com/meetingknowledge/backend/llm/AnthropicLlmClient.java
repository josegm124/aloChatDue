package com.meetingknowledge.backend.llm;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.meetingknowledge.backend.engine.LlmClient;
import com.meetingknowledge.backend.model.LlmRequest;
import com.meetingknowledge.backend.model.LlmResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

/**
 * codex plan section 16/29 (F07). Selected via LLM_PROVIDER=anthropic (see FakeLlmClient's
 * Javadoc for how the conditional-bean selection works). Model is claude-sonnet-5 - the cheapest
 * tier above Haiku, per explicit user instruction (not the skill's claude-opus-5 default).
 */
@Component
@ConditionalOnProperty(name = "mka.llm.provider", havingValue = "anthropic")
public class AnthropicLlmClient implements LlmClient {

    private static final String MODEL = "claude-sonnet-5";
    private static final long MAX_TOKENS = 2048L;

    private final AnthropicClient client;

    public AnthropicLlmClient(@Value("${mka.llm.api-key}") String apiKey) {
        this.client = AnthropicOkHttpClient.builder().apiKey(apiKey).build();
    }

    @Override
    public LlmResponse generate(LlmRequest request) {
        MessageCreateParams params = MessageCreateParams.builder()
                .model(MODEL)
                .maxTokens(MAX_TOKENS)
                .addUserMessage(request.prompt())
                .build();

        Message response = client.messages().create(params);

        String text = response.content().stream()
                .flatMap(block -> block.text().stream())
                .map(block -> block.text())
                .collect(Collectors.joining());

        return new LlmResponse(text);
    }
}
