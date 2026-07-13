package com.aetherai.admin;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.UUID;

public interface ComplianceAuditRepository extends JpaRepository<ComplianceAudit, UUID> {
    long countByActionIn(Collection<String> actions);
}
