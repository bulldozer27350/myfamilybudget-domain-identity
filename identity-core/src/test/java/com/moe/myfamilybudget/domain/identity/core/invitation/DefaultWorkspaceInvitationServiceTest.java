package com.moe.myfamilybudget.domain.identity.core.invitation;

import com.moe.myfamilybudget.domain.identity.api.EmailAddress;
import com.moe.myfamilybudget.domain.identity.api.EmailAlreadyInUseException;
import com.moe.myfamilybudget.domain.identity.api.IdentityUser;
import com.moe.myfamilybudget.domain.identity.api.IdentityUserRepositoryPort;
import com.moe.myfamilybudget.domain.identity.api.UserRole;
import com.moe.myfamilybudget.domain.identity.api.UserWorkspace;
import com.moe.myfamilybudget.domain.identity.api.UserWorkspaceRepositoryPort;
import com.moe.myfamilybudget.domain.identity.api.auth.SecurityAuditEvent;
import com.moe.myfamilybudget.domain.identity.api.auth.SecurityEventType;
import com.moe.myfamilybudget.domain.identity.api.invitation.InvalidInvitationException;
import com.moe.myfamilybudget.domain.identity.api.invitation.InvitationEmailMismatchException;
import com.moe.myfamilybudget.domain.identity.api.invitation.InvitationLimitExceededException;
import com.moe.myfamilybudget.domain.identity.api.invitation.InvitationPolicy;
import com.moe.myfamilybudget.domain.identity.api.invitation.InvitationStatus;
import com.moe.myfamilybudget.domain.identity.api.invitation.WorkspaceInvitation;
import com.moe.myfamilybudget.domain.identity.api.invitation.WorkspaceInvitationRepositoryPort;
import com.moe.myfamilybudget.domain.identity.api.invitation.WorkspaceInvitationService.AcceptedInvitation;
import com.moe.myfamilybudget.domain.identity.api.invitation.WorkspaceInvitationService.CreatedInvitation;
import com.moe.myfamilybudget.domain.identity.core.auth.OpaqueTokenService;
import com.moe.myfamilybudget.domain.identity.core.auth.SecurityAuditService;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultWorkspaceInvitationServiceTest {

    @Test
    void enforcesQuotaOfTwoPerRolling24HoursAndRejectsExistingAccount() {
        TestHarness h = new TestHarness();
        UUID ws = UUID.randomUUID();
        UUID inviter = UUID.randomUUID();
        h.users.save(new IdentityUser(inviter, new EmailAddress("owner@example.fr"), true, "hash", h.now.get(), null,
                UserRole.USER));

        assertThrows(EmailAlreadyInUseException.class,
                () -> h.service.createInvitation(ws, inviter, new EmailAddress("OWNER@example.fr")));

        h.service.createInvitation(ws, inviter, new EmailAddress("a@example.fr"));
        h.service.createInvitation(ws, inviter, new EmailAddress("b@example.fr"));

        assertThrows(InvitationLimitExceededException.class,
                () -> h.service.createInvitation(ws, inviter, new EmailAddress("c@example.fr")));

        h.advanceSeconds(24 * 3600 + 1);
        CreatedInvitation third = h.service.createInvitation(ws, inviter, new EmailAddress("c@example.fr"));
        assertEquals(InvitationStatus.PENDING, third.invitation().status());
    }

    @Test
    void replacesPreviousPendingInvitationForSameEmail() {
        TestHarness h = new TestHarness();
        UUID ws = UUID.randomUUID();
        UUID inviter = UUID.randomUUID();
        EmailAddress target = new EmailAddress("invitee@example.fr");

        CreatedInvitation first = h.service.createInvitation(ws, inviter, target);
        CreatedInvitation second = h.service.createInvitation(ws, inviter, target);

        assertEquals(InvitationStatus.REVOKED,
                h.invitations.findById(first.invitation().id()).orElseThrow().status());
        assertThrows(InvalidInvitationException.class,
                () -> h.service.acceptInvitation(first.rawToken(), target, "hash-pw"));

        AcceptedInvitation accepted = h.service.acceptInvitation(second.rawToken(), target, "hash-pw");
        assertEquals(ws, accepted.membership().workspaceId());
        assertEquals(InvitationStatus.ACCEPTED, accepted.invitation().status());
        assertFalse(accepted.user().emailVerified());
        assertTrue(h.hasEvent(SecurityEventType.INVITATION_ACCEPTED));
    }

    @Test
    void rejectsMismatchingEmailExpiredAndRevokedInvitations() {
        TestHarness h = new TestHarness();
        UUID ws = UUID.randomUUID();
        UUID inviter = UUID.randomUUID();
        EmailAddress target = new EmailAddress("alice@example.fr");

        CreatedInvitation created = h.service.createInvitation(ws, inviter, target);

        assertThrows(InvitationEmailMismatchException.class,
                () -> h.service.acceptInvitation(created.rawToken(), new EmailAddress("bob@example.fr"), "hash"));

        h.advanceSeconds(7L * 24 * 3600 + 1);
        assertEquals(InvitationStatus.EXPIRED, h.service.listInvitations(ws).get(0).status());
        assertThrows(InvalidInvitationException.class,
                () -> h.service.acceptInvitation(created.rawToken(), target, "hash"));

        CreatedInvitation toRevoke = h.service.createInvitation(ws, inviter, new EmailAddress("carol@example.fr"));
        WorkspaceInvitation revoked = h.service.revokeInvitation(ws, inviter, toRevoke.invitation().id());
        assertEquals(InvitationStatus.REVOKED, revoked.status());
        assertThrows(InvalidInvitationException.class,
                () -> h.service.acceptInvitation(toRevoke.rawToken(), new EmailAddress("carol@example.fr"), "hash"));
    }

    private static final class TestHarness {
        final AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-12-30T08:00:00Z"));
        final Clock clock = new Clock() {
            @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
            @Override public Clock withZone(java.time.ZoneId zone) { return this; }
            @Override public Instant instant() { return now.get(); }
        };
        final InMemoryInvitationRepo invitations = new InMemoryInvitationRepo();
        final InMemoryUserRepo users = new InMemoryUserRepo();
        final InMemoryUserWorkspaceRepo memberships = new InMemoryUserWorkspaceRepo();
        final List<SecurityAuditEvent> events = new ArrayList<>();
        final SecurityAuditService audit = new SecurityAuditService(e -> { events.add(e); return e; }, clock);
        final DefaultWorkspaceInvitationService service = new DefaultWorkspaceInvitationService(
                invitations, users, memberships, new OpaqueTokenService(), audit, InvitationPolicy.defaults(), clock);

        void advanceSeconds(long seconds) { now.set(now.get().plusSeconds(seconds)); }
        boolean hasEvent(SecurityEventType type) { return events.stream().anyMatch(e -> e.eventType() == type); }
    }

    private static final class InMemoryInvitationRepo implements WorkspaceInvitationRepositoryPort {
        final Map<UUID, WorkspaceInvitation> store = new HashMap<>();
        @Override public WorkspaceInvitation save(WorkspaceInvitation i) { store.put(i.id(), i); return i; }
        @Override public Optional<WorkspaceInvitation> findById(UUID id) { return Optional.ofNullable(store.get(id)); }
        @Override public Optional<WorkspaceInvitation> findByTokenHash(String h) {
            return store.values().stream().filter(i -> i.tokenHash().equals(h)).findFirst();
        }
        @Override public List<WorkspaceInvitation> findByWorkspaceId(UUID ws) {
            return store.values().stream().filter(i -> i.workspaceId().equals(ws)).toList();
        }
        @Override public Optional<WorkspaceInvitation> findPendingByWorkspaceIdAndEmail(UUID ws, EmailAddress e) {
            return store.values().stream()
                    .filter(i -> i.workspaceId().equals(ws) && i.email().equals(e) && i.status() == InvitationStatus.PENDING)
                    .findFirst();
        }
        @Override public long countByWorkspaceIdAndCreatedAtAfter(UUID ws, Instant since) {
            return store.values().stream()
                    .filter(i -> i.workspaceId().equals(ws) && !i.createdAt().isBefore(since))
                    .count();
        }
    }

    private static final class InMemoryUserRepo implements IdentityUserRepositoryPort {
        final Map<UUID, IdentityUser> store = new HashMap<>();
        @Override public IdentityUser save(IdentityUser u) { store.put(u.id(), u); return u; }
        @Override public Optional<IdentityUser> findById(UUID id) { return Optional.ofNullable(store.get(id)); }
        @Override public Optional<IdentityUser> findByEmail(EmailAddress e) {
            return store.values().stream().filter(u -> u.email().equals(e)).findFirst();
        }
        @Override public boolean existsByEmail(EmailAddress e) {
            return store.values().stream().anyMatch(u -> u.email().equals(e));
        }
    }

    private static final class InMemoryUserWorkspaceRepo implements UserWorkspaceRepositoryPort {
        final Map<UUID, UserWorkspace> store = new HashMap<>();
        @Override public UserWorkspace save(UserWorkspace m) { store.put(m.id(), m); return m; }
        @Override public Optional<UserWorkspace> findByUserId(UUID uid) {
            return store.values().stream().filter(m -> m.userId().equals(uid)).findFirst();
        }
        @Override public Optional<UserWorkspace> findByUserIdAndWorkspaceId(UUID uid, UUID ws) {
            return store.values().stream().filter(m -> m.userId().equals(uid) && m.workspaceId().equals(ws)).findFirst();
        }
        @Override public Optional<UserWorkspace> findActiveSessionByWorkspaceId(UUID ws) {
            return store.values().stream().filter(m -> m.workspaceId().equals(ws) && m.sessionId() != null).findFirst();
        }
        @Override public boolean existsByUserId(UUID uid) {
            return store.values().stream().anyMatch(m -> m.userId().equals(uid));
        }
    }
}
