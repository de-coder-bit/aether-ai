package com.aetherai.ingestion;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface IngestedDocumentRepository extends JpaRepository<IngestedDocument, UUID> { }
