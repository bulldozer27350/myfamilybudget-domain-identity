package com.moe.myfamilybudget.domain.identity.core.persistence;

import com.moe.myfamilybudget.domain.identity.api.invitation.InvitationStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataWorkspaceInvitationRepository extends JpaRepository<WorkspaceInvitationEntity, UUID> {

    Optional<WorkspaceInvitationEntity> findByTokenHash(String tokenHash);

    List<WorkspaceInvitationEntity> findByWorkspaceIdOrderByCreatedAtDesc(UUID workspaceId);

    Optional<WorkspaceInvitationEntity> findByWorkspaceIdAndEmailAndStatus(
            UUID workspaceId, String email, InvitationStatus status);

    long countByWorkspaceIdAndCreatedAtAfter(UUID workspaceId, Instant since);
}
