package com.aetherai.ingestion;

import com.aetherai.admin.AuditService;
import com.aetherai.exception.DocumentProcessingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Documind engine orchestrator: extract -> semantic split -> embed -> persist metadata.
 * Every outcome (success or failure) is written to both PostgreSQL and the audit trail.
 */
@Service
public class DocumentIngestionService {

    private static final Logger log = LoggerFactory.getLogger(DocumentIngestionService.class);

    private final TikaTextExtractor extractor;
    private final SemanticTextSplitter splitter;
    private final EmbeddingPipelineService embeddingPipeline;
    private final IngestedDocumentRepository documents;
    private final AuditService audit;

    public DocumentIngestionService(TikaTextExtractor extractor,
                                    SemanticTextSplitter splitter,
                                    EmbeddingPipelineService embeddingPipeline,
                                    IngestedDocumentRepository documents,
                                    AuditService audit) {
        this.extractor = extractor;
        this.splitter = splitter;
        this.embeddingPipeline = embeddingPipeline;
        this.documents = documents;
        this.audit = audit;
    }

    public IngestionResponse ingest(MultipartFile file, GovernanceTag tag, String username) {
        if (file == null || file.isEmpty()) {
            throw new DocumentProcessingException("Uploaded file is empty.");
        }
        var record = documents.save(new IngestedDocument(
                file.getOriginalFilename(), file.getContentType(), file.getSize(), tag, username));
        try {
            String rawText = extractor.extract(file);
            if (rawText.isBlank()) {
                throw new DocumentProcessingException(
                        "No extractable text found in " + file.getOriginalFilename()
                        + " (scanned image PDFs require OCR).");
            }
            List<String> chunks = splitter.split(rawText);
            int stored = embeddingPipeline.embedAndStore(record.getId(), record.getFilename(), tag, chunks);

            record.markCompleted(stored);
            documents.save(record);
            audit.record(username, "DOCUMENT_INGESTED", record.getFilename(),
                    stored + " chunks embedded, governance=" + tag);
            return new IngestionResponse(record.getId(), record.getFilename(), stored,
                    record.getStatus(), tag);
        } catch (RuntimeException e) {
            record.markFailed(e.getMessage());
            documents.save(record);
            audit.record(username, "DOCUMENT_INGESTION_FAILED", record.getFilename(), e.getMessage());
            log.error("Ingestion failed for '{}'", record.getFilename(), e);
            throw (e instanceof DocumentProcessingException dpe)
                    ? dpe
                    : new DocumentProcessingException("Ingestion pipeline failed: " + e.getMessage(), e);
        }
    }
}
