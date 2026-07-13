package com.aetherai.admin;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.UUID;

public interface ConversationLogRepository extends JpaRepository<ConversationLog, UUID> {

    Page<ConversationLog> findByUsername(String username, Pageable pageable);

    long countByCreatedAtAfter(Instant instant);

    @Query("select avg(c.latencyMs) from ConversationLog c")
    Double averageLatencyMs();

    @Query("select avg(c.latencyMs) from ConversationLog c where c.channel = :channel")
    Double averageLatencyMsByChannel(String channel);

    long countByChannel(String channel);
}
