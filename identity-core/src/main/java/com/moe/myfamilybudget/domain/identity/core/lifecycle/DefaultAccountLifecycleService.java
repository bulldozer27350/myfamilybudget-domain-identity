package com.moe.myfamilybudget.domain.identity.core.lifecycle;

import com.moe.myfamilybudget.domain.identity.api.WorkspaceStatus;
import com.moe.myfamilybudget.domain.identity.api.auth.SecurityEventType;
import com.moe.myfamilybudget.domain.identity.api.lifecycle.AccountLifecycleService;
import com.moe.myfamilybudget.domain.identity.api.lifecycle.EmailDeliverabilityStatus;
import com.moe.myfamilybudget.domain.identity.api.lifecycle.InactivityReminderStage;
import com.moe.myfamilybudget.domain.identity.api.lifecycle.LifecyclePolicy;
import com.moe.myfamilybudget.domain.identity.core.auth.SecurityAuditService;
import com.moe.myfamilybudget.domain.identity.core.lifecycle.LifecycleStorePort.UserLifecycleState;
import com.moe.myfamilybudget.domain.identity.core.lifecycle.LifecycleStorePort.WorkspaceLifecycleState;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implémentation de la suppression avec délai de grâce de 7 jours, du départ d'un Workspace
 * partagé, des rappels d'inactivité conformes RGPD/CNIL (4m / 8m / 23m / suppression à 24m)
 * et du marquage des adresses e-mail non joignables (EPIC-07).
 */
public class DefaultAccountLifecycleService implements AccountLifecycleService {

    private final LifecycleStorePort store;
    private final SecurityAuditService auditService;
    private final LifecyclePolicy policy;
    private final Clock clock;

    public DefaultAccountLifecycleService(
            LifecycleStorePort store,
            SecurityAuditService auditService,
            LifecyclePolicy policy,
            Clock clock) {
        this.store = Objects.requireNonNull(store, "store est obligatoire");
        this.auditService = Objects.requireNonNull(auditService, "auditService est obligatoire");
        this.policy = Objects.requireNonNull(policy, "policy est obligatoire");
        this.clock = Objects.requireNonNull(clock, "clock est obligatoire");
    }

    @Override
    @Transactional
    public WorkspaceDeletionResult requestWorkspaceDeletion(UUID workspaceId, UUID requestedByUserId) {
        Objects.requireNonNull(workspaceId, "workspaceId est obligatoire");
        Instant now = clock.instant();
        WorkspaceLifecycleState ws = store.findWorkspace(workspaceId)
                .orElseThrow(() -> new IllegalStateException("Workspace introuvable : " + workspaceId));

        Instant scheduledAt = ws.status() == WorkspaceStatus.PENDING_DELETION && ws.scheduledDeletionAt() != null
                ? ws.scheduledDeletionAt()
                : now.plus(policy.deletionGracePeriod());

        store.saveWorkspace(new WorkspaceLifecycleState(
                ws.workspaceId(),
                WorkspaceStatus.PENDING_DELETION,
                ws.deletionRequestedAt() != null ? ws.deletionRequestedAt() : now,
                ws.deletionRequestedByUserId() != null ? ws.deletionRequestedByUserId() : requestedByUserId,
                scheduledAt,
                now));

        List<UUID> othersToNotify = store.findMemberUserIdsByWorkspaceId(workspaceId).stream()
                .filter(id -> !Objects.equals(id, requestedByUserId))
                .toList();

        auditService.record(requestedByUserId, SecurityEventType.WORKSPACE_DELETION_REQUESTED,
                "workspace=" + workspaceId + ",scheduledAt=" + scheduledAt);
        return new WorkspaceDeletionResult(workspaceId, scheduledAt, othersToNotify);
    }

    @Override
    @Transactional
    public WorkspaceDeletionResult cancelWorkspaceDeletion(UUID workspaceId, UUID cancelledByUserId) {
        Objects.requireNonNull(workspaceId, "workspaceId est obligatoire");
        Objects.requireNonNull(cancelledByUserId, "cancelledByUserId est obligatoire");
        Instant now = clock.instant();

        WorkspaceLifecycleState ws = store.findWorkspace(workspaceId)
                .orElseThrow(() -> new IllegalStateException("Workspace introuvable : " + workspaceId));
        if (ws.status() != WorkspaceStatus.PENDING_DELETION) {
            throw new IllegalStateException("Aucune suppression en cours pour ce Workspace.");
        }

        store.saveWorkspace(new WorkspaceLifecycleState(
                ws.workspaceId(), WorkspaceStatus.ACTIVE, null, null, null, now));

        List<UUID> membersToNotify = store.findMemberUserIdsByWorkspaceId(workspaceId);
        auditService.record(cancelledByUserId, SecurityEventType.WORKSPACE_DELETION_CANCELLED,
                "workspace=" + workspaceId);
        return new WorkspaceDeletionResult(workspaceId, null, membersToNotify);
    }

    @Override
    @Transactional
    public AccountDeletionResult deleteAccountOrLeaveWorkspace(UUID userId, UUID workspaceId) {
        Objects.requireNonNull(userId, "userId est obligatoire");
        Objects.requireNonNull(workspaceId, "workspaceId est obligatoire");

        List<UUID> members = store.findMemberUserIdsByWorkspaceId(workspaceId);
        if (!members.contains(userId)) {
            throw new IllegalStateException("L'utilisateur n'appartient pas à ce Workspace.");
        }

        if (members.size() <= 1) {
            // Dernier membre : le Workspace entre en délai de grâce de 7 jours (DEL-002).
            WorkspaceDeletionResult result = requestWorkspaceDeletion(workspaceId, userId);
            return new AccountDeletionResult(true, workspaceId, result.scheduledDeletionAt(), false);
        }

        // Workspace partagé : suppression immédiate du compte et de l'association (DEL-002, DEL-003).
        store.deleteUserAccountAndMembership(userId, workspaceId);
        auditService.record(userId, SecurityEventType.ACCOUNT_DELETED, "workspace=" + workspaceId);
        return new AccountDeletionResult(false, workspaceId, null, true);
    }

    @Override
    @Transactional
    public List<UUID> purgeExpiredWorkspaces() {
        Instant now = clock.instant();
        List<WorkspaceLifecycleState> due = store.findWorkspacesDueForPurge(now);
        List<UUID> purgedIds = new ArrayList<>(due.size());
        for (WorkspaceLifecycleState ws : due) {
            store.purgeWorkspaceIdentityData(ws.workspaceId());
            purgedIds.add(ws.workspaceId());
            auditService.record(null, SecurityEventType.WORKSPACE_PURGED, "workspace=" + ws.workspaceId());
        }
        return purgedIds;
    }

    @Override
    @Transactional
    public List<InactivityAction> evaluateInactivity() {
        Instant now = clock.instant();
        List<InactivityAction> actions = new ArrayList<>();

        for (UserLifecycleState user : store.findAllUsers()) {
            InactivityReminderStage targetStage = computeTargetStage(user.referenceActivityAt(), now);
            if (targetStage.ordinal() <= user.inactivityStage().ordinal()) {
                continue;
            }
            store.saveUser(new UserLifecycleState(
                    user.userId(),
                    user.email(),
                    user.referenceActivityAt(),
                    user.deliverabilityStatus(),
                    user.emailUnreachableSince(),
                    targetStage,
                    now));

            SecurityEventType eventType = targetStage == InactivityReminderStage.DELETION_TRIGGERED_24M
                    ? SecurityEventType.INACTIVITY_DELETION_TRIGGERED
                    : SecurityEventType.INACTIVITY_REMINDER_DUE;
            auditService.record(user.userId(), eventType, "stage=" + targetStage.name());
            actions.add(new InactivityAction(user.userId(), user.email(), targetStage));
        }
        return actions;
    }

    @Override
    @Transactional
    public void resetInactivityOnLogin(UUID userId) {
        Objects.requireNonNull(userId, "userId est obligatoire");
        Instant now = clock.instant();
        store.findUser(userId).ifPresent(user -> store.saveUser(new UserLifecycleState(
                user.userId(),
                user.email(),
                now,
                user.deliverabilityStatus(),
                user.emailUnreachableSince(),
                InactivityReminderStage.NONE,
                null)));
    }

    @Override
    @Transactional
    public void markEmailUnreachable(UUID userId) {
        Objects.requireNonNull(userId, "userId est obligatoire");
        Instant now = clock.instant();
        store.findUser(userId).ifPresent(user -> {
            if (user.deliverabilityStatus() == EmailDeliverabilityStatus.UNREACHABLE) {
                return;
            }
            // LIFE-002 : un rebond SMTP ne déclenche JAMAIS de suppression.
            store.saveUser(new UserLifecycleState(
                    user.userId(),
                    user.email(),
                    user.referenceActivityAt(),
                    EmailDeliverabilityStatus.UNREACHABLE,
                    now,
                    user.inactivityStage(),
                    user.lastInactivityNoticeAt()));
            auditService.record(userId, SecurityEventType.EMAIL_MARKED_UNREACHABLE, null);
        });
    }

    private InactivityReminderStage computeTargetStage(Instant referenceActivityAt, Instant now) {
        ZonedDateTime refUtc = ZonedDateTime.ofInstant(referenceActivityAt, ZoneOffset.UTC);
        if (!now.isBefore(refUtc.plusMonths(policy.inactiveDeletionMonths()).toInstant())) {
            return InactivityReminderStage.DELETION_TRIGGERED_24M;
        }
        if (!now.isBefore(refUtc.plusMonths(policy.finalWarningMonths()).toInstant())) {
            return InactivityReminderStage.FINAL_WARNING_23M;
        }
        if (!now.isBefore(refUtc.plusMonths(policy.secondReminderMonths()).toInstant())) {
            return InactivityReminderStage.REMINDER_8M;
        }
        if (!now.isBefore(refUtc.plusMonths(policy.firstReminderMonths()).toInstant())) {
            return InactivityReminderStage.REMINDER_4M;
        }
        return InactivityReminderStage.NONE;
    }
}
