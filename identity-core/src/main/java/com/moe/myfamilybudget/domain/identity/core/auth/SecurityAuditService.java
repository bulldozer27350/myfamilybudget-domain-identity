package com.moe.myfamilybudget.domain.identity.core.auth;

import com.moe.myfamilybudget.domain.identity.api.auth.SecurityAuditEvent;
import com.moe.myfamilybudget.domain.identity.api.auth.SecurityAuditRepositoryPort;
import com.moe.myfamilybudget.domain.identity.api.auth.SecurityEventType;
import java.time.Clock;
import java.util.UUID;

/**
 * Journalisation d'audit des événements de sécurité sans secret (AUTH-005).
 */
public class SecurityAuditService {

    private final SecurityAuditRepositoryPort repository;
    private final Clock clock;

    public SecurityAuditService(SecurityAuditRepositoryPort repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    public SecurityAuditEvent record(UUID userId, SecurityEventType eventType, String detail) {
        return repository.save(new SecurityAuditEvent(
                UUID.randomUUID(),
                userId,
                eventType,
                clock.instant(),
                detail));
    }
}
