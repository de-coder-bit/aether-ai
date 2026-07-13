package com.aetherai.admin;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    private final ComplianceAuditRepository audits;

    public AuditService(ComplianceAuditRepository audits) {
        this.audits = audits;
    }

    public void record(String actor, String action, String resource, String details) {
        audits.save(new ComplianceAudit(actor, action, resource, details));
        log.info("AUDIT {} | {} | {}", actor, action, resource);
    }
}
