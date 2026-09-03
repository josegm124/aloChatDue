package com.meetingknowledge.backend.prompt;

import com.meetingknowledge.backend.model.KnowledgeChunk;
import com.meetingknowledge.backend.model.RetrievedContext;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** codex plan section 15/28: 1 chunk, several chunks, 0 chunks, large chunks, long question. */
class RealPromptBuilderTest {

    private final RealPromptBuilder promptBuilder = new RealPromptBuilder();

    private KnowledgeChunk chunk(String id, String text, String document) {
        return new KnowledgeChunk(id, text, 0.9, "proveedor", document, Map.of());
    }

    @Test
    void oneChunkIsIncludedWithItsSourceDocument() {
        RetrievedContext context = new RetrievedContext(List.of(
                chunk("doc.pdf::1", "El operador no puede modificar datos fiscales.", "doc.pdf")));

        String prompt = promptBuilder.build("¿Quién puede modificar los datos fiscales?", context);

        assertThat(prompt).contains("El operador no puede modificar datos fiscales.");
        assertThat(prompt).contains("(doc.pdf)");
        assertThat(prompt).contains("QUESTION\n¿Quién puede modificar los datos fiscales?");
    }

    @Test
    void severalChunksAreAllIncludedAndNumbered() {
        RetrievedContext context = new RetrievedContext(List.of(
                chunk("a::1", "primer chunk", "a.pdf"),
                chunk("b::2", "segundo chunk", "b.pdf"),
                chunk("c::3", "tercer chunk", "c.pdf")));

        String prompt = promptBuilder.build("pregunta", context);

        assertThat(prompt).contains("[1]").contains("primer chunk");
        assertThat(prompt).contains("[2]").contains("segundo chunk");
        assertThat(prompt).contains("[3]").contains("tercer chunk");
    }

    @Test
    void zeroChunksProducesAnExplicitNoContextMarkerNotAnEmptySection() {
        RetrievedContext context = new RetrievedContext(List.of());

        String prompt = promptBuilder.build("pregunta sin contexto", context);

        assertThat(prompt).contains("no se encontró información relevante");
    }

    @Test
    void largeChunkTextIsNotTruncated() {
        String longText = "palabra ".repeat(2000).strip();
        RetrievedContext context = new RetrievedContext(List.of(chunk("big::1", longText, "big.pdf")));

        String prompt = promptBuilder.build("pregunta", context);

        assertThat(prompt).contains(longText);
    }

    @Test
    void longQuestionIsNotTruncated() {
        String longQuestion = "¿" + "muy ".repeat(1000) + "larga pregunta?";

        String prompt = promptBuilder.build(longQuestion, new RetrievedContext(List.of()));

        assertThat(prompt).endsWith("QUESTION\n" + longQuestion);
    }

    @Test
    void systemInstructionsAskForDirectAnswerFirstAndLanguageMatching() {
        String prompt = promptBuilder.build("q", new RetrievedContext(List.of()));

        assertThat(prompt).contains("Responde primero con la respuesta directa");
        assertThat(prompt).contains("Responde en el mismo idioma en que fue formulada la pregunta");
        assertThat(prompt).contains("No inventes decisiones");
    }
}
