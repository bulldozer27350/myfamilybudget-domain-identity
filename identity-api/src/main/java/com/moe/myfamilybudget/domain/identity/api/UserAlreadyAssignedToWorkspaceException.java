package com.moe.myfamilybudget.domain.identity.api;

import java.util.UUID;

/**
 * Levée lorsqu'un utilisateur déjà rattaché à un Workspace tente d'en rejoindre un second (ID-005).
 */
public class UserAlreadyAssignedToWorkspaceException extends RuntimeException {

    public UserAlreadyAssignedToWorkspaceException(UUID userId) {
        super("L'utilisateur " + userId + " appartient déjà à un Workspace.");
    }
}
