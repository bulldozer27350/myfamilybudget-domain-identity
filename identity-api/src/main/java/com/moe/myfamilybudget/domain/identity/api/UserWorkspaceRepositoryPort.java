package com.moe.myfamilybudget.domain.identity.api;

import java.util.Optional;
import java.util.UUID;

/**
 * Port de persistance de l'association utilisateur / Workspace / session active (ID-003, ID-005).
 */
public interface UserWorkspaceRepositoryPort {

    UserWorkspace save(UserWorkspace membership);

    Optional<UserWorkspace> findByUserId(UUID userId);

    Optional<UserWorkspace> findByUserIdAndWorkspaceId(UUID userId, UUID workspaceId);

    Optional<UserWorkspace> findActiveSessionByWorkspaceId(UUID workspaceId);

    boolean existsByUserId(UUID userId);
}
