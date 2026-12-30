package com.moe.myfamilybudget.domain.identity.api.lifecycle;

import com.moe.myfamilybudget.domain.identity.api.EmailAddress;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Contrat de gestion de la suppression, du départ, de l'inactivité RGPD et des rebonds SMTP
 * (DEL-001 à DEL-004, LIFE-001, LIFE-002).
 */
public interface AccountLifecycleService {

    WorkspaceDeletionResult requestWorkspaceDeletion(UUID workspaceId, UUID requestedByUserId);

    WorkspaceDeletionResult cancelWorkspaceDeletion(UUID workspaceId, UUID cancelledByUserId);

    AccountDeletionResult deleteAccountOrLeaveWorkspace(UUID userId, UUID workspaceId);

    List<UUID> purgeExpiredWorkspaces();

    List<InactivityAction> evaluateInactivity();

    void resetInactivityOnLogin(UUID userId);

    void markEmailUnreachable(UUID userId);

    record WorkspaceDeletionResult(
            UUID workspaceId,
            Instant scheduledDeletionAt,
            List<UUID> memberUserIdsToNotify
    ) {
    }

    record AccountDeletionResult(
            boolean workspaceScheduledForDeletion,
            UUID workspaceId,
            Instant scheduledDeletionAt,
            boolean accountDeleted
    ) {
    }

    record InactivityAction(
            UUID userId,
            EmailAddress email,
            InactivityReminderStage stage
    ) {
    }
}
