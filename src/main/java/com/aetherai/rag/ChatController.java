package com.aetherai.rag;

import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

/** Conversational entry points backed by the RAG orchestration layer. */
@RestController
@RequestMapping("/api/v1/chat")
public class ChatController {

    private final RagOrchestrationService rag;

    public ChatController(RagOrchestrationService rag) {
        this.rag = rag;
    }

    /** Complete (non-streamed) answer with citations and latency. */
    @PostMapping("/query")
    public ResponseEntity<ChatQueryResponse> query(@Valid @RequestBody ChatQueryRequest request,
                                                   Authentication auth) {
        return ResponseEntity.ok(rag.query(auth.getName(), request));
    }

    /** Server-Sent Events token stream for chat UIs. */
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> stream(@Valid @RequestBody ChatQueryRequest request, Authentication auth) {
        return rag.stream(auth.getName(), request);
    }
}
