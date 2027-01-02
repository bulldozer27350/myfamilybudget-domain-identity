package com.moe.myfamilybudget.domain.identity.api;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Identité d'un utilisateur MFB (ID-001).
 */
public record IdentityUser(
        UUID id,
        EmailAddress email,
        boolean emailVerified,
        String passwordHash,
        Instant createdAt,
        Instant lastAuthenticatedAt,
        UserRole role
) {
    public IdentityUser {
        Objects.requireNonNull(id, "id est obligatoire");
        Objects.requireNonNull(email, "email est obligatoire");
        Objects.requireNonNull(createdAt, "createdAt est obligatoire");
        Objects.requireNonNull(role, "role est obligatoire");
    }
}
