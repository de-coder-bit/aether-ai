package com.aetherai.exception;

/** Wraps LLM / embedding provider failures (timeouts, rate limits, 5xx upstream). */
public class LlmServiceException extends RuntimeException {
    public LlmServiceException(String message, Throwable cause) { super(message, cause); }
}
