package com.aetherai.admin;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/** Append-only compliance trail: who did what to which resource, and when. */
@Entity
@Table(name = "compliance_audits", indexes = @Index(name = "idx_audit_ts", columnList = "timestamp"))
public class ComplianceAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 64)
    private String actor;

    @Column(nullable = false, length = 64)
    private String action;

    @Column(nullable = false)
    private String resource;

    @Column(columnDefinition = "TEXT")
    private String details;

    @Column(nullable = false, updatable = false)
    private Instant timestamp = Instant.now();

    protected ComplianceAudit() { }

    public ComplianceAudit(String actor, String action, String resource, String details) {
        this.actor = actor;
        this.action = action;
        this.resource = resource;
        this.details = details;
    }

    public UUID getId() { return id; }
    public String getActor() { return actor; }
    public String getAction() { return action; }
    public String getResource() { return resource; }
    public String getDetails() { return details; }
    public Instant getTimestamp() { return timestamp; }
}
