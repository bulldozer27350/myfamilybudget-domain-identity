package com.moe.myfamilybudget.domain.identity.api.auth;

import java.time.Duration;
import java.util.Objects;

/**
 * Politique de sécurité et durées d'expiration configurables (AUTH-001 à AUTH-003).
 */
public record AuthPolicy(
        Duration idleSessionTimeout,
        Duration absoluteSessionTimeout,
        Duration emailVerificationTtl,
        Duration passwordResetTtl,
        int maxFailedAttempts,
        Duration lockoutDuration
) {
    public AuthPolicy {
        Objects.requireNonNull(idleSessionTimeout, "idleSessionTimeout est obligatoire");
        Objects.requireNonNull(absoluteSessionTimeout, "absoluteSessionTimeout est obligatoire");
        Objects.requireNonNull(emailVerificationTtl, "emailVerificationTtl est obligatoire");
        Objects.requireNonNull(passwordResetTtl, "passwordResetTtl est obligatoire");
        Objects.requireNonNull(lockoutDuration, "lockoutDuration est obligatoire");
        if (maxFailedAttempts <= 0) {
            throw new IllegalArgumentException("maxFailedAttempts doit être > 0");
        }
    }

    public static AuthPolicy defaults() {
        return new AuthPolicy(
                Duration.ofMinutes(30),
                Duration.ofHours(24),
                Duration.ofHours(24),
                Duration.ofHours(1),
                5,
                Duration.ofMinutes(15));
    }
}
