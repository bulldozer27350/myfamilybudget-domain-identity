package com.moe.myfamilybudget.domain.identity.api;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Association entre un utilisateur, son unique Workspace et la session active éventuelle (ID-003, ID-005).
 */
public record UserWorkspace(
        UUID id,
        UUID userId,
        UUID workspaceId,
        UUID sessionId,
        boolean enabled,
        Instant createdAt,
        Instant updatedAt
) {
    public UserWorkspace {
        Objects.requireNonNull(id, "id est obligatoire");
        Objects.requireNonNull(userId, "userId est obligatoire");
        Objects.requireNonNull(workspaceId, "workspaceId est obligatoire");
        Objects.requireNonNull(createdAt, "createdAt est obligatoire");
        Objects.requireNonNull(updatedAt, "updatedAt est obligatoire");
    }
}
