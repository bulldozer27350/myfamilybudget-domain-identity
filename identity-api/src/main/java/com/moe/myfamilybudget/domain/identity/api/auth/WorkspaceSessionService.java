package com.moe.myfamilybudget.domain.identity.api.auth;

import java.util.UUID;

/**
 * Contrat de gestion de l'exclusivité de session par Workspace (SESS-001).
 */
public interface WorkspaceSessionService {

    /**
     * Acquiert la session exclusive du Workspace pour la session donnée.
     *
     * @param forceReplace {@code true} uniquement après confirmation explicite de l'utilisateur
     */
    WorkspaceSessionClaim claimWorkspaceSession(
            UUID userId, UUID workspaceId, UUID sessionId, boolean forceReplace);

    /**
     * Libère le Workspace si la session donnée en est actuellement détentrice.
     */
    void releaseSession(UUID userId, UUID workspaceId, UUID sessionId);

    /**
     * Nettoie la référence de session sur le Workspace si celle-ci est expirée ou révoquée.
     *
     * @return {@code true} si une session expirée/révoquée a été libérée
     */
    boolean releaseExpiredSession(UUID workspaceId);

    record WorkspaceSessionClaim(
            UUID workspaceId,
            UUID sessionId,
            boolean replacedPrevious,
            UUID previousUserId,
            UUID previousSessionId
    ) {
    }
}
