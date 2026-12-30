package com.moe.myfamilybudget.domain.identity.api;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Périmètre de données partagées entre ses membres (ID-002).
 */
public record Workspace(
        UUID id,
        String name,
        WorkspaceStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    public Workspace {
        Objects.requireNonNull(id, "id est obligatoire");
        Objects.requireNonNull(status, "status est obligatoire");
        Objects.requireNonNull(createdAt, "createdAt est obligatoire");
        Objects.requireNonNull(updatedAt, "updatedAt est obligatoire");
    }
}
