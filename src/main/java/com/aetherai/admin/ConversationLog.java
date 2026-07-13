package com.aetherai.admin;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/** Immutable record of every LLM exchange (RAG or AGENT) for governance and analytics. */
@Entity
@Table(name = "conversation_logs", indexes = {
        @Index(name = "idx_conv_username", columnList = "username"),
        @Index(name = "idx_conv_created", columnList = "createdAt")
})
public class ConversationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 64)
    private String username;

    @Column(nullable = false, length = 64)
    private String sessionId;

    /** Origin channel: RAG (grounded Q&A) or AGENT (tool-calling workflows). */
    @Column(nullable = false, length = 16)
    private String channel;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String query;

    @Column(columnDefinition = "TEXT")
    private String response;

    /** Comma-joined "filename#chunkIndex" citations used for the answer. */
    @Column(columnDefinition = "TEXT")
    private String sources;

    private long latencyMs;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected ConversationLog() { }

    public ConversationLog(String username, String sessionId, String channel,
                           String query, String response, String sources, long latencyMs) {
        this.username = username;
        this.sessionId = sessionId;
        this.channel = channel;
        this.query = query;
        this.response = response;
        this.sources = sources;
        this.latencyMs = latencyMs;
    }

    public UUID getId() { return id; }
    public String getUsername() { return username; }
    public String getSessionId() { return sessionId; }
    public String getChannel() { return channel; }
    public String getQuery() { return query; }
    public String getResponse() { return response; }
    public String getSources() { return sources; }
    public long getLatencyMs() { return latencyMs; }
    public Instant getCreatedAt() { return createdAt; }
}
