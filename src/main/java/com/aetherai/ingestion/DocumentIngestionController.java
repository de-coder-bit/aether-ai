package com.aetherai.ingestion;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** Upload surface of the Documind engine (ANALYST/ADMIN only, enforced in SecurityConfig). */
@RestController
@RequestMapping("/api/v1/documents")
public class DocumentIngestionController {

    private final DocumentIngestionService ingestionService;
    private final IngestedDocumentRepository documents;

    public DocumentIngestionController(DocumentIngestionService ingestionService,
                                       IngestedDocumentRepository documents) {
        this.ingestionService = ingestionService;
        this.documents = documents;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<IngestionResponse> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "governance", defaultValue = "INTERNAL") GovernanceTag governance,
            Authentication auth) {
        var result = ingestionService.ingest(file, governance, auth.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    @GetMapping
    public Page<IngestedDocument> list(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return documents.findAll(pageable);
    }
}
