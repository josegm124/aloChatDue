package com.meetingknowledge.backend.llm;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.core.http.StreamResponse;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.RawMessageStreamEvent;
import com.meetingknowledge.backend.engine.AnswerStreamListener;
import com.meetingknowledge.backend.engine.LlmClient;
import com.meetingknowledge.backend.engine.StreamingLlmClient;
import com.meetingknowledge.backend.model.LlmRequest;
import com.meetingknowledge.backend.model.LlmResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

/**
 * codex plan section 16/29 (F07), streaming section 31 (F09). Selected via LLM_PROVIDER=anthropic
 * (see FakeLlmClient's Javadoc for how the conditional-bean selection works). Model is
 * claude-sonnet-5 - the cheapest tier above Haiku, per explicit user instruction (not the skill's
 * claude-opus-5 default).
 */
@Component
@ConditionalOnProperty(name = "mka.llm.provider", havingValue = "anthropic")
public class AnthropicLlmClient implements LlmClient, StreamingLlmClient {

    private static final String MODEL = "claude-sonnet-5";
    private static final long MAX_TOKENS = 2048L;

    private final AnthropicClient client;

    public AnthropicLlmClient(@Value("${mka.llm.api-key}") String apiKey) {
        this.client = AnthropicOkHttpClient.builder().apiKey(apiKey).build();
    }

    @Override
    public LlmResponse generate(LlmRequest request) {
        try {
            Message response = client.messages().create(buildParams(request));

            String text = response.content().stream()
                    .flatMap(block -> block.text().stream())
                    .map(block -> block.text())
                    .collect(Collectors.joining());

            return new LlmResponse(text);
        } catch (RuntimeException e) {
            throw new LlmProviderException("Anthropic request failed", e);
        }
    }

    @Override
    public void generateStream(LlmRequest request, AnswerStreamListener listener) {
        try (StreamResponse<RawMessageStreamEvent> streamResponse = client.messages().createStreaming(buildParams(request))) {
            streamResponse.stream()
                    .flatMap(event -> event.contentBlockDelta().stream())
                    .flatMap(deltaEvent -> deltaEvent.delta().text().stream())
                    .forEach(textDelta -> listener.onDelta(textDelta.text()));
            listener.onComplete();
        } catch (RuntimeException e) {
            listener.onError(new LlmProviderException("Anthropic streaming request failed", e));
        }
    }

    private MessageCreateParams buildParams(LlmRequest request) {
        return MessageCreateParams.builder()
                .model(MODEL)
                .maxTokens(MAX_TOKENS)
                .addUserMessage(request.prompt())
                .build();
    }
}
