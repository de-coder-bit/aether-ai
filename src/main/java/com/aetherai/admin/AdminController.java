package com.aetherai.admin;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * Admin Dashboard API (ADMIN only — enforced both at URL level and via @PreAuthorize).
 * Feeds the metrics panel, conversation-history explorer and compliance viewer.
 */
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final MetricsService metrics;
    private final ConversationLogRepository conversations;
    private final ComplianceAuditRepository audits;

    public AdminController(MetricsService metrics,
                           ConversationLogRepository conversations,
                           ComplianceAuditRepository audits) {
        this.metrics = metrics;
        this.conversations = conversations;
        this.audits = audits;
    }

    @GetMapping("/metrics")
    public AgentMetrics metrics() {
        return metrics.snapshot();
    }

    @GetMapping("/conversations")
    public Page<ConversationLog> conversations(
            @RequestParam(required = false) String username,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return username == null || username.isBlank()
                ? conversations.findAll(pageable)
                : conversations.findByUsername(username, pageable);
    }

    @GetMapping("/audits")
    public Page<ComplianceAudit> audits(
            @PageableDefault(size = 20, sort = "timestamp", direction = Sort.Direction.DESC) Pageable pageable) {
        return audits.findAll(pageable);
    }
}
