package com.aetherai.rag;

/** Citation payload returned alongside every RAG answer. */
public record SourceRef(int block, String source, int chunkIndex, double score) { }
