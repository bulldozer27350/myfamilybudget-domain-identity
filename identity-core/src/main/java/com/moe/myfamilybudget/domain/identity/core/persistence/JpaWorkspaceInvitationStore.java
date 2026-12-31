package com.moe.myfamilybudget.domain.identity.core.persistence;

import com.moe.myfamilybudget.domain.identity.api.EmailAddress;
import com.moe.myfamilybudget.domain.identity.api.invitation.InvitationStatus;
import com.moe.myfamilybudget.domain.identity.api.invitation.WorkspaceInvitation;
import com.moe.myfamilybudget.domain.identity.api.invitation.WorkspaceInvitationRepositoryPort;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaWorkspaceInvitationStore implements WorkspaceInvitationRepositoryPort {

    private final SpringDataWorkspaceInvitationRepository repository;

    public JpaWorkspaceInvitationStore(SpringDataWorkspaceInvitationRepository repository) {
        this.repository = repository;
    }

    @Override
    public WorkspaceInvitation save(WorkspaceInvitation invitation) {
        WorkspaceInvitationEntity entity = repository.findById(invitation.id())
                .orElseGet(WorkspaceInvitationEntity::new);
        entity.setId(invitation.id());
        entity.setWorkspaceId(invitation.workspaceId());
        entity.setInvitedByUserId(invitation.invitedByUserId());
        entity.setEmail(invitation.email().value());
        entity.setTokenHash(invitation.tokenHash());
        entity.setStatus(invitation.status());
        entity.setExpiresAt(invitation.expiresAt());
        entity.setAcceptedAt(invitation.acceptedAt());
        entity.setRevokedAt(invitation.revokedAt());
        entity.setCreatedAt(invitation.createdAt());
        return toDomain(repository.save(entity));
    }

    @Override
    public Optional<WorkspaceInvitation> findById(UUID id) {
        return repository.findById(id).map(JpaWorkspaceInvitationStore::toDomain);
    }

    @Override
    public Optional<WorkspaceInvitation> findByTokenHash(String tokenHash) {
        return repository.findByTokenHash(tokenHash).map(JpaWorkspaceInvitationStore::toDomain);
    }

    @Override
    public List<WorkspaceInvitation> findByWorkspaceId(UUID workspaceId) {
        return repository.findByWorkspaceIdOrderByCreatedAtDesc(workspaceId).stream()
                .map(JpaWorkspaceInvitationStore::toDomain)
                .toList();
    }

    @Override
    public Optional<WorkspaceInvitation> findPendingByWorkspaceIdAndEmail(UUID workspaceId, EmailAddress email) {
        return repository.findByWorkspaceIdAndEmailAndStatus(
                        workspaceId, email.value(), InvitationStatus.PENDING)
                .map(JpaWorkspaceInvitationStore::toDomain);
    }

    @Override
    public long countByWorkspaceIdAndCreatedAtAfter(UUID workspaceId, Instant since) {
        return repository.countByWorkspaceIdAndCreatedAtAfter(workspaceId, since);
    }

    private static WorkspaceInvitation toDomain(WorkspaceInvitationEntity e) {
        return new WorkspaceInvitation(
                e.getId(),
                e.getWorkspaceId(),
                e.getInvitedByUserId(),
                new EmailAddress(e.getEmail()),
                e.getTokenHash(),
                e.getStatus(),
                e.getExpiresAt(),
                e.getAcceptedAt(),
                e.getRevokedAt(),
                e.getCreatedAt());
    }
}
