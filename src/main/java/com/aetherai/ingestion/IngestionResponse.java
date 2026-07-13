package com.aetherai.ingestion;

import java.util.UUID;

public record IngestionResponse(UUID documentId, String filename, int chunksStored,
                                IngestionStatus status, GovernanceTag governanceTag) { }
