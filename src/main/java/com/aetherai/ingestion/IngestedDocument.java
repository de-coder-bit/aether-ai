package com.aetherai.ingestion;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

/** PostgreSQL metadata record for every file pushed through the Documind engine. */
@Entity
@Table(name = "ingested_documents")
public class IngestedDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String filename;

    private String contentType;
    private long sizeBytes;
    private int chunkCount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private IngestionStatus status = IngestionStatus.PROCESSING;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private GovernanceTag governanceTag = GovernanceTag.INTERNAL;

    @Column(nullable = false, length = 64)
    private String uploadedBy;

    @Column(columnDefinition = "TEXT")
    private String errorMessage;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected IngestedDocument() { }

    public IngestedDocument(String filename, String contentType, long sizeBytes,
                            GovernanceTag governanceTag, String uploadedBy) {
        this.filename = filename;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.governanceTag = governanceTag;
        this.uploadedBy = uploadedBy;
    }

    public UUID getId() { return id; }
    public String getFilename() { return filename; }
    public String getContentType() { return contentType; }
    public long getSizeBytes() { return sizeBytes; }
    public int getChunkCount() { return chunkCount; }
    public IngestionStatus getStatus() { return status; }
    public GovernanceTag getGovernanceTag() { return governanceTag; }
    public String getUploadedBy() { return uploadedBy; }
    public String getErrorMessage() { return errorMessage; }
    public Instant getCreatedAt() { return createdAt; }

    public void markCompleted(int chunkCount) {
        this.chunkCount = chunkCount;
        this.status = IngestionStatus.COMPLETED;
    }

    public void markFailed(String errorMessage) {
        this.status = IngestionStatus.FAILED;
        this.errorMessage = errorMessage;
    }
}
