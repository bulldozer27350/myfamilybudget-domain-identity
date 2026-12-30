package com.moe.myfamilybudget.domain.identity.api.auth;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Jeton d'action à usage unique stocké uniquement sous forme hashée (AUTH-001, AUTH-002).
 */
public record ActionToken(
        UUID id,
        UUID userId,
        TokenType type,
        String tokenHash,
        Instant expiresAt,
        Instant consumedAt,
        Instant createdAt
) {
    public ActionToken {
        Objects.requireNonNull(id, "id est obligatoire");
        Objects.requireNonNull(userId, "userId est obligatoire");
        Objects.requireNonNull(type, "type est obligatoire");
        Objects.requireNonNull(tokenHash, "tokenHash est obligatoire");
        Objects.requireNonNull(expiresAt, "expiresAt est obligatoire");
        Objects.requireNonNull(createdAt, "createdAt est obligatoire");
    }

    public boolean isConsumed() {
        return consumedAt != null;
    }

    public boolean isExpired(Instant now) {
        return !now.isBefore(expiresAt);
    }
}
