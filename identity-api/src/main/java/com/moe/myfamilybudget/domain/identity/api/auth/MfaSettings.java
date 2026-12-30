package com.moe.myfamilybudget.domain.identity.api.auth;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Configuration MFA (TOTP) optionnelle d'un utilisateur (AUTH-004).
 */
public record MfaSettings(
        UUID userId,
        boolean enabled,
        String totpSecretBase32,
        Instant enabledAt
) {
    public MfaSettings {
        Objects.requireNonNull(userId, "userId est obligatoire");
        Objects.requireNonNull(totpSecretBase32, "totpSecretBase32 est obligatoire");
    }
}
