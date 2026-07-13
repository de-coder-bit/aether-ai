package com.aetherai.ingestion;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Semantic, overlap-aware splitter.
 *
 * Strategy: segment the raw text into sentences (java.text.BreakIterator gives
 * locale-aware sentence boundaries), then greedily pack whole sentences into
 * chunks of ~chunkSize characters. Each new chunk begins with the trailing
 * `chunkOverlap` characters of its predecessor (cut on a word boundary) so that
 * facts straddling a chunk border remain retrievable — the classic RAG
 * "context bleed" mitigation.
 */
@Component
public class SemanticTextSplitter {

    private final int chunkSize;
    private final int chunkOverlap;

    public SemanticTextSplitter(@Value("${aether.rag.chunk-size}") int chunkSize,
                                @Value("${aether.rag.chunk-overlap}") int chunkOverlap) {
        if (chunkOverlap >= chunkSize) {
            throw new IllegalArgumentException("chunk-overlap must be smaller than chunk-size");
        }
        this.chunkSize = chunkSize;
        this.chunkOverlap = chunkOverlap;
    }

    public List<String> split(String text) {
        String normalized = text.replaceAll("[ \\t]+", " ")
                                .replaceAll("\\n{3,}", "\n\n")
                                .strip();
        if (normalized.isEmpty()) return List.of();

        List<String> sentences = segmentSentences(normalized);
        List<String> chunks = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        for (String sentence : sentences) {
            // Close the current chunk when adding this sentence would overflow it.
            if (!current.isEmpty() && current.length() + sentence.length() > chunkSize) {
                chunks.add(current.toString().strip());
                current = new StringBuilder(overlapTail(current.toString()));
            }
            current.append(sentence);
        }
        if (!current.toString().isBlank()) {
            chunks.add(current.toString().strip());
        }
        return List.copyOf(chunks);
    }

    private List<String> segmentSentences(String text) {
        List<String> sentences = new ArrayList<>();
        BreakIterator it = BreakIterator.getSentenceInstance(Locale.ENGLISH);
        it.setText(text);
        int start = it.first();
        for (int end = it.next(); end != BreakIterator.DONE; start = end, end = it.next()) {
            sentences.add(text.substring(start, end));
        }
        return sentences;
    }

    /** Trailing overlap of the previous chunk, snapped to the next word boundary. */
    private String overlapTail(String chunk) {
        if (chunk.length() <= chunkOverlap) return chunk;
        int cut = chunk.length() - chunkOverlap;
        int space = chunk.indexOf(' ', cut);
        return (space > 0 ? chunk.substring(space + 1) : chunk.substring(cut)) + " ";
    }
}
