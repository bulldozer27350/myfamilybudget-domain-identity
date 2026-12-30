package com.moe.myfamilybudget.domain.identity.api;

import java.util.UUID;

/**
 * Contrat d'inscription et de rattachement initial compte / Workspace (ID-004, ID-005).
 */
public interface IdentityRegistrationService {

    /**
     * Crée de façon atomique un utilisateur non vérifié, son Workspace initial actif
     * et l'association {@link UserWorkspace} sans session active.
     */
    RegistrationResult registerWithNewWorkspace(EmailAddress email, String passwordHash, String workspaceName);

    /**
     * Rattache un utilisateur à un Workspace en appliquant la règle « un compte, un Workspace ».
     */
    UserWorkspace assignUserToWorkspace(UUID userId, UUID workspaceId);

    record RegistrationResult(
            IdentityUser user,
            Workspace workspace,
            UserWorkspace membership
    ) {
    }
}
