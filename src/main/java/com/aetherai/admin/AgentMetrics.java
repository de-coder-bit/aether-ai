package com.aetherai.admin;

/** Snapshot consumed by the Admin Dashboard performance panel. */
public record AgentMetrics(
        long totalQueries,
        long ragQueries,
        long agentExecutions,
        long queriesLast24h,
        double avgLatencyMs,
        double avgAgentLatencyMs,
        long toolInvocations) { }
