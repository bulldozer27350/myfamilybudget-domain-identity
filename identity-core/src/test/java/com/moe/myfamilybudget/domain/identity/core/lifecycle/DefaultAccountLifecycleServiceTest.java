package com.moe.myfamilybudget.domain.identity.core.lifecycle;

import com.moe.myfamilybudget.domain.identity.api.EmailAddress;
import com.moe.myfamilybudget.domain.identity.api.WorkspaceStatus;
import com.moe.myfamilybudget.domain.identity.api.auth.SecurityAuditEvent;
import com.moe.myfamilybudget.domain.identity.api.auth.SecurityEventType;
import com.moe.myfamilybudget.domain.identity.api.lifecycle.AccountLifecycleService.AccountDeletionResult;
import com.moe.myfamilybudget.domain.identity.api.lifecycle.AccountLifecycleService.InactivityAction;
import com.moe.myfamilybudget.domain.identity.api.lifecycle.AccountLifecycleService.WorkspaceDeletionResult;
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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultAccountLifecycleServiceTest {

    @Test
    void requestsCancelsAndPurgesWorkspaceAfterSevenDayGracePeriod() {
        TestHarness h = new TestHarness();
        UUID ws = UUID.randomUUID();
        UUID alice = UUID.randomUUID();
        UUID bob = UUID.randomUUID();
        h.addWorkspace(ws);
        h.addMember(ws, alice, "alice@example.fr");
        h.addMember(ws, bob, "bob@example.fr");

        WorkspaceDeletionResult req = h.service.requestWorkspaceDeletion(ws, alice);
        assertEquals(List.of(bob), req.memberUserIdsToNotify());
        assertEquals(WorkspaceStatus.PENDING_DELETION, h.store.findWorkspace(ws).orElseThrow().status());

        WorkspaceDeletionResult cancelled = h.service.cancelWorkspaceDeletion(ws, bob);
        assertEquals(2, cancelled.memberUserIdsToNotify().size());
        assertEquals(WorkspaceStatus.ACTIVE, h.store.findWorkspace(ws).orElseThrow().status());

        h.service.requestWorkspaceDeletion(ws, alice);
        h.advanceDays(6);
        assertTrue(h.service.purgeExpiredWorkspaces().isEmpty());

        h.advanceDays(2);
        assertEquals(List.of(ws), h.service.purgeExpiredWorkspaces());
        assertTrue(h.store.findWorkspace(ws).isEmpty());
    }

    @Test
    void leavingSharedWorkspaceDeletesOnlyAccountWhileLastMemberSchedulesWorkspaceDeletion() {
        TestHarness h = new TestHarness();
        UUID ws = UUID.randomUUID();
        UUID alice = UUID.randomUUID();
        UUID bob = UUID.randomUUID();
        h.addWorkspace(ws);
        h.addMember(ws, alice, "alice@example.fr");
        h.addMember(ws, bob, "bob@example.fr");

        AccountDeletionResult bobLeft = h.service.deleteAccountOrLeaveWorkspace(bob, ws);
        assertTrue(bobLeft.accountDeleted());
        assertFalse(bobLeft.workspaceScheduledForDeletion());
        assertEquals(List.of(alice), h.store.findMemberUserIdsByWorkspaceId(ws));

        AccountDeletionResult aliceLeft = h.service.deleteAccountOrLeaveWorkspace(alice, ws);
        assertFalse(aliceLeft.accountDeleted());
        assertTrue(aliceLeft.workspaceScheduledForDeletion());
        assertEquals(WorkspaceStatus.PENDING_DELETION, h.store.findWorkspace(ws).orElseThrow().status());
    }

    @Test
    void executesRgpdInactivityCycleIdempotentlyAndResetsOnLogin() {
        TestHarness h = new TestHarness();
        UUID ws = UUID.randomUUID();
        UUID alice = UUID.randomUUID();
        h.addWorkspace(ws);
        h.addMember(ws, alice, "alice@example.fr");

        h.advanceMonths(4);
        List<InactivityAction> m4 = h.service.evaluateInactivity();
        assertEquals(1, m4.size());
        assertEquals(InactivityReminderStage.REMINDER_4M, m4.get(0).stage());
        // Idempotent
        assertTrue(h.service.evaluateInactivity().isEmpty());

        h.advanceMonths(4);
        assertEquals(InactivityReminderStage.REMINDER_8M, h.service.evaluateInactivity().get(0).stage());

        h.advanceMonths(15);
        assertEquals(InactivityReminderStage.FINAL_WARNING_23M, h.service.evaluateInactivity().get(0).stage());

        h.advanceMonths(1);
        assertEquals(InactivityReminderStage.DELETION_TRIGGERED_24M, h.service.evaluateInactivity().get(0).stage());

        // Reset sur reconnexion
        h.service.resetInactivityOnLogin(alice);
        assertEquals(InactivityReminderStage.NONE, h.store.findUser(alice).orElseThrow().inactivityStage());
        assertTrue(h.service.evaluateInactivity().isEmpty());
    }

    @Test
    void marksEmailUnreachableWithoutDeletingAccount() {
        TestHarness h = new TestHarness();
        UUID ws = UUID.randomUUID();
        UUID alice = UUID.randomUUID();
        h.addWorkspace(ws);
        h.addMember(ws, alice, "alice@example.fr");

        h.service.markEmailUnreachable(alice);
        UserLifecycleState state = h.store.findUser(alice).orElseThrow();
        assertEquals(EmailDeliverabilityStatus.UNREACHABLE, state.deliverabilityStatus());
        assertEquals(List.of(alice), h.store.findMemberUserIdsByWorkspaceId(ws));
        assertTrue(h.events.stream().anyMatch(e -> e.eventType() == SecurityEventType.EMAIL_MARKED_UNREACHABLE));
    }

    private static final class TestHarness {
        final AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-01-01T10:00:00Z"));
        final Clock clock = new Clock() {
            @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
            @Override public Clock withZone(java.time.ZoneId zone) { return this; }
            @Override public Instant instant() { return now.get(); }
        };
        final InMemoryLifecycleStore store = new InMemoryLifecycleStore();
        final List<SecurityAuditEvent> events = new ArrayList<>();
        final SecurityAuditService audit = new SecurityAuditService(e -> { events.add(e); return e; }, clock);
        final DefaultAccountLifecycleService service = new DefaultAccountLifecycleService(
                store, audit, LifecyclePolicy.defaults(), clock);

        void addWorkspace(UUID ws) {
            store.saveWorkspace(new WorkspaceLifecycleState(
                    ws, WorkspaceStatus.ACTIVE, null, null, null, now.get()));
        }

        void addMember(UUID ws, UUID userId, String email) {
            store.members.computeIfAbsent(ws, k -> new HashSet<>()).add(userId);
            store.saveUser(new UserLifecycleState(
                    userId, new EmailAddress(email), now.get(),
                    EmailDeliverabilityStatus.DELIVERABLE, null, InactivityReminderStage.NONE, null));
        }

        void advanceDays(long days) { now.set(now.get().plusSeconds(days * 86400)); }
        void advanceMonths(long months) {
            now.set(ZonedDateTime.ofInstant(now.get(), ZoneOffset.UTC).plusMonths(months).toInstant());
        }
    }

    private static final class InMemoryLifecycleStore implements LifecycleStorePort {
        final Map<UUID, WorkspaceLifecycleState> workspaces = new HashMap<>();
        final Map<UUID, Set<UUID>> members = new HashMap<>();
        final Map<UUID, UserLifecycleState> users = new HashMap<>();

        @Override public Optional<WorkspaceLifecycleState> findWorkspace(UUID id) { return Optional.ofNullable(workspaces.get(id)); }
        @Override public void saveWorkspace(WorkspaceLifecycleState ws) { workspaces.put(ws.workspaceId(), ws); }
        @Override public List<WorkspaceLifecycleState> findWorkspacesDueForPurge(Instant now) {
            return workspaces.values().stream()
                    .filter(w -> w.status() == WorkspaceStatus.PENDING_DELETION
                            && w.scheduledDeletionAt() != null
                            && !now.isBefore(w.scheduledDeletionAt()))
                    .toList();
        }
        @Override public void purgeWorkspaceIdentityData(UUID ws) {
            workspaces.remove(ws);
            Set<UUID> uids = members.remove(ws);
            if (uids != null) { uids.forEach(users::remove); }
        }
        @Override public List<UUID> findMemberUserIdsByWorkspaceId(UUID ws) {
            return members.getOrDefault(ws, Set.of()).stream().sorted().toList();
        }
        @Override public void deleteUserAccountAndMembership(UUID userId, UUID ws) {
            users.remove(userId);
            members.getOrDefault(ws, Set.of()).remove(userId);
        }
        @Override public List<UserLifecycleState> findAllUsers() { return List.copyOf(users.values()); }
        @Override public Optional<UserLifecycleState> findUser(UUID id) { return Optional.ofNullable(users.get(id)); }
        @Override public void saveUser(UserLifecycleState user) { users.put(user.userId(), user); }
    }
}
