package com.aetherai.admin;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
public class MetricsService {

    private final ConversationLogRepository logs;
    private final ComplianceAuditRepository audits;

    public MetricsService(ConversationLogRepository logs, ComplianceAuditRepository audits) {
        this.logs = logs;
        this.audits = audits;
    }

    public AgentMetrics snapshot() {
        Double avg = logs.averageLatencyMs();
        Double avgAgent = logs.averageLatencyMsByChannel("AGENT");
        return new AgentMetrics(
                logs.count(),
                logs.countByChannel("RAG"),
                logs.countByChannel("AGENT"),
                logs.countByCreatedAtAfter(Instant.now().minus(Duration.ofHours(24))),
                avg == null ? 0.0 : avg,
                avgAgent == null ? 0.0 : avgAgent,
                audits.countByActionIn(List.of("REFUND_PROCESSED", "TICKET_CREATED")));
    }
}
