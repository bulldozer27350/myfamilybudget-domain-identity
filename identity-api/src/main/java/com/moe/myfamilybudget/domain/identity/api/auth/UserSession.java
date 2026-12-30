package com.moe.myfamilybudget.domain.identity.api.auth;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Session opaque d'un utilisateur, stockée sous forme hashée (AUTH-003).
 */
public record UserSession(
        UUID id,
        UUID userId,
        String tokenHash,
        Instant createdAt,
        Instant lastActivityAt,
        Instant expiresAt,
        Instant revokedAt
) {
    public UserSession {
        Objects.requireNonNull(id, "id est obligatoire");
        Objects.requireNonNull(userId, "userId est obligatoire");
        Objects.requireNonNull(tokenHash, "tokenHash est obligatoire");
        Objects.requireNonNull(createdAt, "createdAt est obligatoire");
        Objects.requireNonNull(lastActivityAt, "lastActivityAt est obligatoire");
        Objects.requireNonNull(expiresAt, "expiresAt est obligatoire");
    }

    public boolean isRevoked() {
        return revokedAt != null;
    }
}
