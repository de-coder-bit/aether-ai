package com.aetherai.rag;

import com.aetherai.admin.ConversationLog;
import com.aetherai.admin.ConversationLogRepository;
import com.aetherai.exception.LlmServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Retrieval-Augmented Generation flow:
 *
 *   1. EMBED   — vectorStore.similaritySearch() embeds the user query with the
 *                same OpenAI embedding model used at ingest time.
 *   2. RETRIEVE— Pinecone returns the top-k chunks above the similarity threshold.
 *   3. AUGMENT — chunks are rendered as numbered context blocks and injected
 *                into the strict, anti-hallucination system prompt
 *                (see PromptTemplates.RAG_SYSTEM). This is the context-injection
 *                step: the LLM only ever sees curated, cited enterprise data.
 *   4. GENERATE— the ChatClient calls the LLM; the answer plus source refs and
 *                latency is persisted to PostgreSQL for admin governance.
 */
@Service
public class RagOrchestrationService {

    private static final Logger log = LoggerFactory.getLogger(RagOrchestrationService.class);
    private static final String NO_CONTEXT_ANSWER = "I could not find this in the knowledge base.";

    private final ChatClient chatClient;
    private final VectorStore vectorStore;
    private final ConversationLogRepository logs;
    private final int topK;
    private final double similarityThreshold;

    public RagOrchestrationService(ChatClient chatClient,
                                   VectorStore vectorStore,
                                   ConversationLogRepository logs,
                                   @Value("${aether.rag.top-k}") int topK,
                                   @Value("${aether.rag.similarity-threshold}") double similarityThreshold) {
        this.chatClient = chatClient;
        this.vectorStore = vectorStore;
        this.logs = logs;
        this.topK = topK;
        this.similarityThreshold = similarityThreshold;
    }

    public ChatQueryResponse query(String username, ChatQueryRequest request) {
        long start = System.currentTimeMillis();
        String sessionId = sessionOf(request);

        // 1-2. Embed the query and retrieve the most relevant chunks.
        List<Document> hits = retrieve(request.query());
        List<SourceRef> sources = toSourceRefs(hits);

        String answer;
        if (hits.isEmpty()) {
            // Grounded refusal: no context means no generation — hallucination guard.
            answer = NO_CONTEXT_ANSWER;
        } else {
            // 3. AUGMENT: inject numbered context blocks into the system prompt.
            String systemPrompt = PromptTemplates.RAG_SYSTEM.formatted(renderContext(hits));
            // 4. GENERATE.
            answer = callLlm(systemPrompt, request.query());
        }

        long latency = System.currentTimeMillis() - start;
        persistLog(username, sessionId, "RAG", request.query(), answer, sources, latency);
        return new ChatQueryResponse(answer, sources, sessionId, latency);
    }

    /** Streaming variant: emits tokens as they arrive, then logs the full transcript. */
    public Flux<String> stream(String username, ChatQueryRequest request) {
        long start = System.currentTimeMillis();
        String sessionId = sessionOf(request);

        List<Document> hits = retrieve(request.query());
        if (hits.isEmpty()) {
            persistLog(username, sessionId, "RAG", request.query(), NO_CONTEXT_ANSWER, List.of(),
                    System.currentTimeMillis() - start);
            return Flux.just(NO_CONTEXT_ANSWER);
        }

        String systemPrompt = PromptTemplates.RAG_SYSTEM.formatted(renderContext(hits));
        StringBuilder transcript = new StringBuilder();
        return chatClient.prompt()
                .system(systemPrompt)
                .user(request.query())
                .stream()
                .content()
                .doOnNext(transcript::append)
                .doOnComplete(() -> persistLog(username, sessionId, "RAG", request.query(),
                        transcript.toString(), toSourceRefs(hits),
                        System.currentTimeMillis() - start))
                .onErrorMap(e -> new LlmServiceException("LLM streaming failed", e));
    }

    private List<Document> retrieve(String query) {
        List<Document> hits = vectorStore.similaritySearch(SearchRequest.builder()
                .query(query)
                .topK(topK)
                .similarityThreshold(similarityThreshold)
                .build());
        log.info("Retrieved {} chunks (topK={}, threshold={})", hits.size(), topK, similarityThreshold);
        return hits;
    }

    /** Numbered context blocks: [n] (source #chunk) <text> — numbers match the citations. */
    private String renderContext(List<Document> hits) {
        return IntStream.range(0, hits.size())
                .mapToObj(i -> "[%d] (%s #%s)%n%s".formatted(
                        i + 1,
                        meta(hits.get(i), "source"),
                        meta(hits.get(i), "chunkIndex"),
                        hits.get(i).getText()))
                .collect(Collectors.joining("\n\n---\n\n"));
    }

    private List<SourceRef> toSourceRefs(List<Document> hits) {
        return IntStream.range(0, hits.size())
                .mapToObj(i -> {
                    Document d = hits.get(i);
                    double score = d.getScore() == null ? 0.0 : d.getScore();
                    int chunkIndex = (int) Double.parseDouble(meta(d, "chunkIndex"));
                    return new SourceRef(i + 1, meta(d, "source"), chunkIndex, score);
                })
                .toList();
    }

    private String callLlm(String systemPrompt, String userQuery) {
        try {
            return chatClient.prompt()
                    .system(systemPrompt)
                    .user(userQuery)
                    .call()
                    .content();
        } catch (Exception e) {
            throw new LlmServiceException("Chat completion failed or timed out", e);
        }
    }

    private void persistLog(String username, String sessionId, String channel, String query,
                            String answer, List<SourceRef> sources, long latencyMs) {
        String sourceSummary = sources.stream()
                .map(s -> s.source() + "#" + s.chunkIndex())
                .collect(Collectors.joining(", "));
        logs.save(new ConversationLog(username, sessionId, channel, query, answer, sourceSummary, latencyMs));
    }

    private String sessionOf(ChatQueryRequest request) {
        return request.sessionId() == null || request.sessionId().isBlank()
                ? UUID.randomUUID().toString()
                : request.sessionId();
    }

    private String meta(Document d, String key) {
        Object v = d.getMetadata().get(key);
        return v == null ? "unknown" : String.valueOf(v);
    }
}
