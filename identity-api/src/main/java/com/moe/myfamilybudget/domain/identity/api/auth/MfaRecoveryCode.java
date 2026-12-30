package com.moe.myfamilybudget.domain.identity.api.auth;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Code de récupération MFA à usage unique stocké hashé (AUTH-004).
 */
public record MfaRecoveryCode(
        UUID id,
        UUID userId,
        String codeHash,
        Instant usedAt,
        Instant createdAt
) {
    public MfaRecoveryCode {
        Objects.requireNonNull(id, "id est obligatoire");
        Objects.requireNonNull(userId, "userId est obligatoire");
        Objects.requireNonNull(codeHash, "codeHash est obligatoire");
        Objects.requireNonNull(createdAt, "createdAt est obligatoire");
    }

    public boolean isUsed() {
        return usedAt != null;
    }
}
