package com.aetherai.rag;

import java.util.List;

public record ChatQueryResponse(String answer, List<SourceRef> sources,
                                String sessionId, long latencyMs) { }
