package com.aetherai.rag;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChatQueryRequest(
        @NotBlank @Size(max = 4000) String query,
        String sessionId) { }
