package com.moe.myfamilybudget.domain.identity.api.auth;

import java.time.Instant;
import java.util.UUID;

/**
 * Levée lorsqu'un Workspace est déjà détenu par une session active valide
 * et que la reprise n'a pas été explicitement confirmée (SESS-001).
 *
 * <p>N'expose aucun jeton ni donnée sensible.</p>
 */
public class WorkspaceAlreadyLockedException extends RuntimeException {

    private final UUID workspaceId;
    private final UUID holderSessionId;
    private final Instant holderLastActivityAt;

    public WorkspaceAlreadyLockedException(
            UUID workspaceId, UUID holderSessionId, Instant holderLastActivityAt) {
        super("Le Workspace " + workspaceId + " est déjà utilisé par une autre session active.");
        this.workspaceId = workspaceId;
        this.holderSessionId = holderSessionId;
        this.holderLastActivityAt = holderLastActivityAt;
    }

    public UUID getWorkspaceId() {
        return workspaceId;
    }

    public UUID getHolderSessionId() {
        return holderSessionId;
    }

    public Instant getHolderLastActivityAt() {
        return holderLastActivityAt;
    }
}
