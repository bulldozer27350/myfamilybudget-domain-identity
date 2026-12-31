package com.moe.myfamilybudget.domain.identity.core.persistence;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import com.moe.myfamilybudget.domain.identity.api.EmailAddress;
import com.moe.myfamilybudget.domain.identity.api.WorkspaceStatus;
import com.moe.myfamilybudget.domain.identity.core.lifecycle.LifecycleStorePort;

/**
 * Adaptateur JPA du cycle de vie des comptes et Workspaces (données d'identité uniquement).
 */
@Repository
public class JpaLifecycleStore implements LifecycleStorePort {

    private final SpringDataWorkspaceRepository workspaces;
    private final SpringDataUserWorkspaceRepository memberships;
    private final SpringDataIdentityUserRepository users;
    private final SpringDataUserSessionRepository sessions;
    private final SpringDataActionTokenRepository tokens;
    private final SpringDataMfaSettingsRepository mfaSettings;
    private final SpringDataMfaRecoveryCodeRepository mfaCodes;
    private final SpringDataWorkspaceInvitationRepository invitations;

    public JpaLifecycleStore(SpringDataWorkspaceRepository workspaces,
                             SpringDataUserWorkspaceRepository memberships,
                             SpringDataIdentityUserRepository users,
                             SpringDataUserSessionRepository sessions,
                             SpringDataActionTokenRepository tokens,
                             SpringDataMfaSettingsRepository mfaSettings,
                             SpringDataMfaRecoveryCodeRepository mfaCodes,
                             SpringDataWorkspaceInvitationRepository invitations) {
        this.workspaces = workspaces;
        this.memberships = memberships;
        this.users = users;
        this.sessions = sessions;
        this.tokens = tokens;
        this.mfaSettings = mfaSettings;
        this.mfaCodes = mfaCodes;
        this.invitations = invitations;
    }

    @Override
    public Optional<WorkspaceLifecycleState> findWorkspace(UUID workspaceId) {
        return workspaces.findById(workspaceId).map(JpaLifecycleStore::toState);
    }

    @Override
    @Transactional
    public void saveWorkspace(WorkspaceLifecycleState state) {
        WorkspaceEntity entity = workspaces.findById(state.workspaceId())
                .orElseThrow(() -> new IllegalStateException("Workspace introuvable : " + state.workspaceId()));
        entity.setStatus(state.status());
        entity.setDeletionRequestedAt(state.deletionRequestedAt());
        entity.setDeletionRequestedByUserId(state.deletionRequestedByUserId());
        entity.setScheduledDeletionAt(state.scheduledDeletionAt());
        entity.setUpdatedAt(state.updatedAt());
        workspaces.save(entity);
    }

    @Override
    public List<WorkspaceLifecycleState> findWorkspacesDueForPurge(Instant now) {
        return workspaces.findAll().stream()
                .filter(w -> w.getStatus() == WorkspaceStatus.PENDING_DELETION)
                .filter(w -> w.getScheduledDeletionAt() != null && !w.getScheduledDeletionAt().isAfter(now))
                .map(JpaLifecycleStore::toState)
                .toList();
    }

    @Override
    @Transactional
    public void purgeWorkspaceIdentityData(UUID workspaceId) {
        List<UUID> memberIds = findMemberUserIdsByWorkspaceId(workspaceId);
        invitations.deleteAll(invitations.findByWorkspaceIdOrderByCreatedAtDesc(workspaceId));
        invitations.flush();
        memberIds.forEach(userId -> deleteUserAccountAndMembership(userId, workspaceId));
        workspaces.findById(workspaceId).ifPresent(workspaces::delete);
    }

    @Override
    public List<UUID> findMemberUserIdsByWorkspaceId(UUID workspaceId) {
        return memberships.findAll().stream()
                .filter(m -> m.getWorkspaceId().equals(workspaceId))
                .map(UserWorkspaceEntity::getUserId)
                .toList();
    }

    @Override
    @Transactional
    public void deleteUserAccountAndMembership(UUID userId, UUID workspaceId) {
        memberships.findByUserIdAndWorkspaceId(userId, workspaceId).ifPresent(memberships::delete);
        invitations.deleteAll(invitations.findAll().stream()
                .filter(i -> userId.equals(i.getInvitedByUserId()))
                .toList());
        sessions.deleteAll(sessions.findByUserId(userId));
        tokens.deleteAll(tokens.findByUserId(userId));
        mfaCodes.deleteAll(mfaCodes.findByUserId(userId));
        mfaSettings.findById(userId).ifPresent(mfaSettings::delete);
        // Les lignes dépendantes doivent disparaître avant l'utilisateur (clés étrangères).
        memberships.flush();
        invitations.flush();
        sessions.flush();
        tokens.flush();
        mfaCodes.flush();
        mfaSettings.flush();
        users.findById(userId).ifPresent(users::delete);
        users.flush();
    }

    @Override
    public List<UserLifecycleState> findAllUsers() {
        return users.findAll().stream().map(JpaLifecycleStore::toState).toList();
    }

    @Override
    public Optional<UserLifecycleState> findUser(UUID userId) {
        return users.findById(userId).map(JpaLifecycleStore::toState);
    }

    @Override
    @Transactional
    public void saveUser(UserLifecycleState state) {
        IdentityUserEntity entity = users.findById(state.userId())
                .orElseThrow(() -> new IllegalStateException("Utilisateur introuvable : " + state.userId()));
        // La date de référence est la dernière authentification connue.
        if (!state.referenceActivityAt().equals(reference(entity))) {
            entity.setLastAuthenticatedAt(state.referenceActivityAt());
        }
        entity.setEmailDeliverabilityStatus(state.deliverabilityStatus());
        entity.setEmailUnreachableSince(state.emailUnreachableSince());
        entity.setInactivityStage(state.inactivityStage());
        entity.setLastInactivityNoticeAt(state.lastInactivityNoticeAt());
        users.save(entity);
    }

    private static Instant reference(IdentityUserEntity e) {
        return e.getLastAuthenticatedAt() != null ? e.getLastAuthenticatedAt() : e.getCreatedAt();
    }

    private static WorkspaceLifecycleState toState(WorkspaceEntity w) {
        return new WorkspaceLifecycleState(w.getId(), w.getStatus(), w.getDeletionRequestedAt(),
                w.getDeletionRequestedByUserId(), w.getScheduledDeletionAt(), w.getUpdatedAt());
    }

    private static UserLifecycleState toState(IdentityUserEntity e) {
        return new UserLifecycleState(e.getId(), new EmailAddress(e.getEmail()), reference(e),
                e.getEmailDeliverabilityStatus(), e.getEmailUnreachableSince(),
                e.getInactivityStage(), e.getLastInactivityNoticeAt());
    }
}
