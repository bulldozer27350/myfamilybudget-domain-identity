package com.moe.myfamilybudget.domain.identity.api.invitation;

import com.moe.myfamilybudget.domain.identity.api.EmailAddress;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkspaceInvitationRepositoryPort {

    WorkspaceInvitation save(WorkspaceInvitation invitation);

    Optional<WorkspaceInvitation> findById(UUID id);

    Optional<WorkspaceInvitation> findByTokenHash(String tokenHash);

    List<WorkspaceInvitation> findByWorkspaceId(UUID workspaceId);

    Optional<WorkspaceInvitation> findPendingByWorkspaceIdAndEmail(UUID workspaceId, EmailAddress email);

    long countByWorkspaceIdAndCreatedAtAfter(UUID workspaceId, Instant since);
}
