package com.aetherai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Aether AI — Enterprise Document Intelligence (Documind) & Conversational Agent Platform.
 * Modules: ingestion (Documind engine), rag (LLM orchestration), agent (tool calling), admin (governance).
 */
@SpringBootApplication
public class AetherAiApplication {
    public static void main(String[] args) {
        SpringApplication.run(AetherAiApplication.class, args);
    }
}
