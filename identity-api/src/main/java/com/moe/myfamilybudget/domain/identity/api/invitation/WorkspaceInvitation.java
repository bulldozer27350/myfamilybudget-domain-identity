package com.moe.myfamilybudget.domain.identity.api.invitation;

import com.moe.myfamilybudget.domain.identity.api.EmailAddress;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record WorkspaceInvitation(
        UUID id,
        UUID workspaceId,
        UUID invitedByUserId,
        EmailAddress email,
        String tokenHash,
        InvitationStatus status,
        Instant expiresAt,
        Instant acceptedAt,
        Instant revokedAt,
        Instant createdAt
) {
    public WorkspaceInvitation {
        Objects.requireNonNull(id, "id est obligatoire");
        Objects.requireNonNull(workspaceId, "workspaceId est obligatoire");
        Objects.requireNonNull(invitedByUserId, "invitedByUserId est obligatoire");
        Objects.requireNonNull(email, "email est obligatoire");
        Objects.requireNonNull(tokenHash, "tokenHash est obligatoire");
        Objects.requireNonNull(status, "status est obligatoire");
        Objects.requireNonNull(expiresAt, "expiresAt est obligatoire");
        Objects.requireNonNull(createdAt, "createdAt est obligatoire");
    }
}
