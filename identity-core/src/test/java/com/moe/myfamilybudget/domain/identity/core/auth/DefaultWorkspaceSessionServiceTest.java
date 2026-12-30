package com.moe.myfamilybudget.domain.identity.core.auth;

import com.moe.myfamilybudget.domain.identity.api.UserWorkspace;
import com.moe.myfamilybudget.domain.identity.api.UserWorkspaceRepositoryPort;
import com.moe.myfamilybudget.domain.identity.api.auth.AuthPolicy;
import com.moe.myfamilybudget.domain.identity.api.auth.SecurityAuditEvent;
import com.moe.myfamilybudget.domain.identity.api.auth.SecurityEventType;
import com.moe.myfamilybudget.domain.identity.api.auth.UserSession;
import com.moe.myfamilybudget.domain.identity.api.auth.UserSessionRepositoryPort;
import com.moe.myfamilybudget.domain.identity.api.auth.WorkspaceAlreadyLockedException;
import com.moe.myfamilybudget.domain.identity.api.auth.WorkspaceSessionService.WorkspaceSessionClaim;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultWorkspaceSessionServiceTest {

    @Test
    void claimsFreeWorkspaceAndReleasesCleanly() {
        TestHarness h = new TestHarness();
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UserSession session = h.addMemberWithSession(userId, workspaceId);

        WorkspaceSessionClaim claim = h.service.claimWorkspaceSession(userId, workspaceId, session.id(), false);

        assertEquals(workspaceId, claim.workspaceId());
        assertEquals(session.id(), claim.sessionId());
        assertFalse(claim.replacedPrevious());
        assertNull(claim.previousUserId());
        assertEquals(session.id(), h.memberships.findByUserId(userId).orElseThrow().sessionId());
        assertTrue(h.hasEvent(SecurityEventType.WORKSPACE_SESSION_CLAIMED));

        h.service.releaseSession(userId, workspaceId, session.id());
        assertNull(h.memberships.findByUserId(userId).orElseThrow().sessionId());
        assertTrue(h.hasEvent(SecurityEventType.WORKSPACE_SESSION_RELEASED));
    }

    @Test
    void throwsWorkspaceAlreadyLockedWithMetadataAndReplacesOnConfirmation() {
        TestHarness h = new TestHarness();
        UUID workspaceId = UUID.randomUUID();
        UUID alice = UUID.randomUUID();
        UUID bob = UUID.randomUUID();
        UserSession aliceSession = h.addMemberWithSession(alice, workspaceId);
        UserSession bobSession = h.addMemberWithSession(bob, workspaceId);

        h.service.claimWorkspaceSession(alice, workspaceId, aliceSession.id(), false);

        WorkspaceAlreadyLockedException conflict = assertThrows(
                WorkspaceAlreadyLockedException.class,
                () -> h.service.claimWorkspaceSession(bob, workspaceId, bobSession.id(), false));
        assertEquals(workspaceId, conflict.getWorkspaceId());
        assertEquals(aliceSession.id(), conflict.getHolderSessionId());
        assertEquals(aliceSession.lastActivityAt(), conflict.getHolderLastActivityAt());

        WorkspaceSessionClaim replaced = h.service.claimWorkspaceSession(bob, workspaceId, bobSession.id(), true);
        assertTrue(replaced.replacedPrevious());
        assertEquals(alice, replaced.previousUserId());
        assertEquals(aliceSession.id(), replaced.previousSessionId());
        assertNull(h.memberships.findByUserId(alice).orElseThrow().sessionId());
        assertTrue(h.sessions.findById(aliceSession.id()).orElseThrow().isRevoked());
        assertEquals(bobSession.id(), h.memberships.findByUserId(bob).orElseThrow().sessionId());
        assertTrue(h.hasEvent(SecurityEventType.WORKSPACE_SESSION_REPLACED));
    }

    @Test
    void lazilyReleasesExpiredSessionWithoutForcingReplacement() {
        TestHarness h = new TestHarness();
        UUID workspaceId = UUID.randomUUID();
        UUID alice = UUID.randomUUID();
        UUID bob = UUID.randomUUID();
        UserSession aliceSession = h.addMemberWithSession(alice, workspaceId);

        h.service.claimWorkspaceSession(alice, workspaceId, aliceSession.id(), false);

        // Avance au-delà de l'expiration d'inactivité (30 min)
        h.advanceSeconds(31 * 60);
        UserSession bobSession = h.addMemberWithSession(bob, workspaceId);

        WorkspaceSessionClaim claim = h.service.claimWorkspaceSession(bob, workspaceId, bobSession.id(), false);
        assertFalse(claim.replacedPrevious());
        assertNull(h.memberships.findByUserId(alice).orElseThrow().sessionId());
        assertEquals(bobSession.id(), h.memberships.findByUserId(bob).orElseThrow().sessionId());
    }

    @Test
    void releaseExpiredSessionClearsOnlyExpiredHolders() {
        TestHarness h = new TestHarness();
        UUID workspaceId = UUID.randomUUID();
        UUID alice = UUID.randomUUID();
        UserSession aliceSession = h.addMemberWithSession(alice, workspaceId);

        h.service.claimWorkspaceSession(alice, workspaceId, aliceSession.id(), false);
        assertFalse(h.service.releaseExpiredSession(workspaceId));

        h.advanceSeconds(31 * 60);
        assertTrue(h.service.releaseExpiredSession(workspaceId));
        assertNull(h.memberships.findByUserId(alice).orElseThrow().sessionId());
    }

    private static final class TestHarness {
        final AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-12-30T08:00:00Z"));
        final Clock clock = new Clock() {
            @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
            @Override public Clock withZone(java.time.ZoneId zone) { return this; }
            @Override public Instant instant() { return now.get(); }
        };
        final InMemoryUserWorkspaceRepo memberships = new InMemoryUserWorkspaceRepo();
        final InMemorySessionRepo sessions = new InMemorySessionRepo();
        final List<SecurityAuditEvent> events = new ArrayList<>();
        final SecurityAuditService audit = new SecurityAuditService(e -> { events.add(e); return e; }, clock);
        final DefaultWorkspaceSessionService service = new DefaultWorkspaceSessionService(
                memberships, sessions, audit, AuthPolicy.defaults(), clock);

        void advanceSeconds(long seconds) {
            now.set(now.get().plusSeconds(seconds));
        }

        UserSession addMemberWithSession(UUID userId, UUID workspaceId) {
            Instant t = now.get();
            memberships.save(new UserWorkspace(UUID.randomUUID(), userId, workspaceId, null, true, t, t));
            return sessions.save(new UserSession(
                    UUID.randomUUID(), userId, "hash-" + UUID.randomUUID(), t, t, t.plusSeconds(86400), null));
        }

        boolean hasEvent(SecurityEventType type) {
            return events.stream().anyMatch(e -> e.eventType() == type);
        }
    }

    private static final class InMemoryUserWorkspaceRepo implements UserWorkspaceRepositoryPort {
        final Map<UUID, UserWorkspace> store = new HashMap<>();

        @Override public UserWorkspace save(UserWorkspace m) { store.put(m.id(), m); return m; }
        @Override public Optional<UserWorkspace> findByUserId(UUID userId) {
            return store.values().stream().filter(m -> m.userId().equals(userId)).findFirst();
        }
        @Override public Optional<UserWorkspace> findByUserIdAndWorkspaceId(UUID userId, UUID workspaceId) {
            return store.values().stream()
                    .filter(m -> m.userId().equals(userId) && m.workspaceId().equals(workspaceId))
                    .findFirst();
        }
        @Override public Optional<UserWorkspace> findActiveSessionByWorkspaceId(UUID workspaceId) {
            return store.values().stream()
                    .filter(m -> m.workspaceId().equals(workspaceId) && m.sessionId() != null)
                    .findFirst();
        }
        @Override public boolean existsByUserId(UUID userId) {
            return store.values().stream().anyMatch(m -> m.userId().equals(userId));
        }
    }

    private static final class InMemorySessionRepo implements UserSessionRepositoryPort {
        final Map<UUID, UserSession> store = new HashMap<>();

        @Override public UserSession save(UserSession s) { store.put(s.id(), s); return s; }
        @Override public Optional<UserSession> findById(UUID id) { return Optional.ofNullable(store.get(id)); }
        @Override public Optional<UserSession> findByTokenHash(String h) {
            return store.values().stream().filter(s -> s.tokenHash().equals(h)).findFirst();
        }
        @Override public List<UserSession> findActiveByUserId(UUID uid) {
            return store.values().stream().filter(s -> s.userId().equals(uid) && !s.isRevoked()).toList();
        }
        @Override public void revokeAllByUserId(UUID uid, Instant revokedAt) {
            store.replaceAll((id, s) -> s.userId().equals(uid)
                    ? new UserSession(s.id(), s.userId(), s.tokenHash(), s.createdAt(), s.lastActivityAt(), s.expiresAt(), revokedAt)
                    : s);
        }
        @Override public void revokeAllOtherByUserId(UUID uid, UUID keepId, Instant revokedAt) {
            store.replaceAll((id, s) -> s.userId().equals(uid) && !s.id().equals(keepId)
                    ? new UserSession(s.id(), s.userId(), s.tokenHash(), s.createdAt(), s.lastActivityAt(), s.expiresAt(), revokedAt)
                    : s);
        }
    }
}
