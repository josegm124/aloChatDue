package com.meetingknowledge.backend.prompt;

import com.meetingknowledge.backend.engine.PromptBuilder;
import com.meetingknowledge.backend.model.KnowledgeChunk;
import com.meetingknowledge.backend.model.RetrievedContext;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * codex plan section 15. Provider-agnostic: only produces a prompt string, never talks to an
 * LLM SDK. Empty context is made explicit in the prompt itself (section 18) rather than silently
 * omitted, so the model doesn't infer context that isn't there.
 */
@Component
public class RealPromptBuilder implements PromptBuilder {

    private static final String SYSTEM = """
            Eres un asistente para reuniones técnicas.

            Reglas:
            - Responde primero con la respuesta directa.
            - Usa el contexto recuperado como fuente de verdad para decisiones del proyecto.
            - Puedes explicar conceptos técnicos usando conocimiento general.
            - No inventes decisiones, fechas, responsables o reglas internas.
            - Si el contexto no contiene la respuesta, dilo claramente.
            - Responde en el mismo idioma en que fue formulada la pregunta.
            - Mantén la primera parte suficientemente corta para poder leerla en una reunión.""";

    private static final String NO_CONTEXT_MARKER =
            "(no se encontró información relevante en la base de conocimiento)";

    @Override
    public String build(String question, RetrievedContext context) {
        String contextSection = context.isEmpty()
                ? NO_CONTEXT_MARKER
                : formatChunks(context.chunks());

        return SYSTEM
                + "\n\nCONTEXT\n" + contextSection
                + "\n\nQUESTION\n" + question;
    }

    private String formatChunks(List<KnowledgeChunk> chunks) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < chunks.size(); i++) {
            KnowledgeChunk chunk = chunks.get(i);
            sb.append("[").append(i + 1).append("]");
            if (chunk.document() != null) {
                sb.append(" (").append(chunk.document()).append(")");
            }
            sb.append("\n").append(chunk.text());
            if (i < chunks.size() - 1) {
                sb.append("\n\n");
            }
        }
        return sb.toString();
    }
}
