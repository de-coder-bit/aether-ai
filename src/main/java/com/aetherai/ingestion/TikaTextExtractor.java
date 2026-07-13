package com.aetherai.ingestion;

import com.aetherai.exception.DocumentProcessingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.core.io.InputStreamResource;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Wraps Spring AI's TikaDocumentReader (Apache Tika under the hood).
 * Tika auto-detects the format and extracts body text, headers and flattened
 * table content from PDF, DOCX, XLSX, PPTX, HTML and plain text.
 */
@Component
public class TikaTextExtractor {

    private static final Logger log = LoggerFactory.getLogger(TikaTextExtractor.class);

    public String extract(MultipartFile file) {
        try {
            var resource = new InputStreamResource(file.getInputStream());
            List<Document> pages = new TikaDocumentReader(resource).get();
            String text = pages.stream()
                    .map(Document::getText)
                    .filter(t -> t != null && !t.isBlank())
                    .collect(Collectors.joining("\n\n"));
            log.info("Tika extracted {} chars from '{}'", text.length(), file.getOriginalFilename());
            return text;
        } catch (IOException e) {
            throw new DocumentProcessingException(
                    "Could not read uploaded file: " + file.getOriginalFilename(), e);
        }
    }
}
