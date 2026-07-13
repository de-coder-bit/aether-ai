package com.aetherai.ingestion;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * Converts text chunks into Spring AI Documents and upserts them to Pinecone.
 *
 * vectorStore.add(..) internally batches the chunks through the configured
 * OpenAI EmbeddingModel (text-embedding-3-small, 1536 dims) and writes the
 * resulting vectors + metadata to the Pinecone index. The metadata carried on
 * each vector (docId, source, chunkIndex, governance) is what powers citations
 * and governance filtering at query time.
 */
@Service
public class EmbeddingPipelineService {

    private static final Logger log = LoggerFactory.getLogger(EmbeddingPipelineService.class);

    private final VectorStore vectorStore;

    public EmbeddingPipelineService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    public int embedAndStore(UUID docId, String filename, GovernanceTag tag, List<String> chunks) {
        List<Document> documents = IntStream.range(0, chunks.size())
                .mapToObj(i -> new Document(chunks.get(i), Map.of(
                        "docId", docId.toString(),
                        "source", filename,
                        "chunkIndex", i,
                        "governance", tag.name())))
                .toList();

        vectorStore.add(documents); // embed + upsert in one call
        log.info("Embedded and stored {} chunks for '{}' [{}]", documents.size(), filename, tag);
        return documents.size();
    }
}
