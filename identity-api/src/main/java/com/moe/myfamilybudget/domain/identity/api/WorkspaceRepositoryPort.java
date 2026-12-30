package com.moe.myfamilybudget.domain.identity.api;

import java.util.Optional;
import java.util.UUID;

/**
 * Port de persistance des Workspaces (ID-002).
 */
public interface WorkspaceRepositoryPort {

    Workspace save(Workspace workspace);

    Optional<Workspace> findById(UUID id);
}
