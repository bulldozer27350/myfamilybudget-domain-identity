package com.moe.myfamilybudget.domain.identity.api.auth;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Entrée d'audit de sécurité (sans mot de passe, jeton ni secret SMTP ; AUTH-005).
 */
public record SecurityAuditEvent(
        UUID id,
        UUID userId,
        SecurityEventType eventType,
        Instant occurredAt,
        String detail
) {
    public SecurityAuditEvent {
        Objects.requireNonNull(id, "id est obligatoire");
        Objects.requireNonNull(eventType, "eventType est obligatoire");
        Objects.requireNonNull(occurredAt, "occurredAt est obligatoire");
    }
}
