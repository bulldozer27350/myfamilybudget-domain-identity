package com.moe.myfamilybudget.domain.identity.core.lifecycle;

import com.moe.myfamilybudget.domain.identity.api.EmailAddress;
import com.moe.myfamilybudget.domain.identity.api.WorkspaceStatus;
import com.moe.myfamilybudget.domain.identity.api.lifecycle.EmailDeliverabilityStatus;
import com.moe.myfamilybudget.domain.identity.api.lifecycle.InactivityReminderStage;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Port interne de persistance pour les opérations de cycle de vie et RGPD (EPIC-07).
 */
public interface LifecycleStorePort {

    Optional<WorkspaceLifecycleState> findWorkspace(UUID workspaceId);

    void saveWorkspace(WorkspaceLifecycleState workspace);

    List<WorkspaceLifecycleState> findWorkspacesDueForPurge(Instant now);

    void purgeWorkspaceIdentityData(UUID workspaceId);

    List<UUID> findMemberUserIdsByWorkspaceId(UUID workspaceId);

    void deleteUserAccountAndMembership(UUID userId, UUID workspaceId);

    List<UserLifecycleState> findAllUsers();

    Optional<UserLifecycleState> findUser(UUID userId);

    void saveUser(UserLifecycleState user);

    record WorkspaceLifecycleState(
            UUID workspaceId,
            WorkspaceStatus status,
            Instant deletionRequestedAt,
            UUID deletionRequestedByUserId,
            Instant scheduledDeletionAt,
            Instant updatedAt
    ) {
    }

    record UserLifecycleState(
            UUID userId,
            EmailAddress email,
            Instant referenceActivityAt,
            EmailDeliverabilityStatus deliverabilityStatus,
            Instant emailUnreachableSince,
            InactivityReminderStage inactivityStage,
            Instant lastInactivityNoticeAt
    ) {
    }
}
