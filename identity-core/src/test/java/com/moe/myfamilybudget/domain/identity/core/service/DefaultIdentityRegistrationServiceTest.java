package com.moe.myfamilybudget.domain.identity.core.service;

import com.moe.myfamilybudget.domain.identity.api.EmailAddress;
import com.moe.myfamilybudget.domain.identity.api.EmailAlreadyInUseException;
import com.moe.myfamilybudget.domain.identity.api.IdentityRegistrationService.RegistrationResult;
import com.moe.myfamilybudget.domain.identity.api.IdentityUser;
import com.moe.myfamilybudget.domain.identity.api.IdentityUserRepositoryPort;
import com.moe.myfamilybudget.domain.identity.api.UserAlreadyAssignedToWorkspaceException;
import com.moe.myfamilybudget.domain.identity.api.UserWorkspace;
import com.moe.myfamilybudget.domain.identity.api.UserWorkspaceRepositoryPort;
import com.moe.myfamilybudget.domain.identity.api.Workspace;
import com.moe.myfamilybudget.domain.identity.api.WorkspaceRepositoryPort;
import com.moe.myfamilybudget.domain.identity.api.WorkspaceStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultIdentityRegistrationServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-30T07:00:00Z");

    @Test
    void registersUserWorkspaceAndMembershipAtomically() {
        InMemoryUserRepo users = new InMemoryUserRepo();
        InMemoryWorkspaceRepo workspaces = new InMemoryWorkspaceRepo();
        InMemoryUserWorkspaceRepo memberships = new InMemoryUserWorkspaceRepo();
        DefaultIdentityRegistrationService service = new DefaultIdentityRegistrationService(
                users, workspaces, memberships, Clock.fixed(FIXED_NOW, ZoneOffset.UTC));

        RegistrationResult result = service.registerWithNewWorkspace(
                new EmailAddress("Parent@Example.FR"), "hash-argon2", "Foyer Dupont");

        assertNotNull(result.user().id());
        assertEquals("parent@example.fr", result.user().email().value());
        assertFalse(result.user().emailVerified());
        assertEquals("hash-argon2", result.user().passwordHash());
        assertEquals(FIXED_NOW, result.user().createdAt());
        assertNull(result.user().lastAuthenticatedAt());

        assertEquals("Foyer Dupont", result.workspace().name());
        assertEquals(WorkspaceStatus.ACTIVE, result.workspace().status());
        assertEquals(FIXED_NOW, result.workspace().createdAt());

        assertEquals(result.user().id(), result.membership().userId());
        assertEquals(result.workspace().id(), result.membership().workspaceId());
        assertNull(result.membership().sessionId());
        assertTrue(result.membership().enabled());
    }

    @Test
    void rejectsDuplicateEmailWithoutCreatingWorkspaceOrMembership() {
        InMemoryUserRepo users = new InMemoryUserRepo();
        InMemoryWorkspaceRepo workspaces = new InMemoryWorkspaceRepo();
        InMemoryUserWorkspaceRepo memberships = new InMemoryUserWorkspaceRepo();
        DefaultIdentityRegistrationService service = new DefaultIdentityRegistrationService(
                users, workspaces, memberships, Clock.fixed(FIXED_NOW, ZoneOffset.UTC));

        service.registerWithNewWorkspace(new EmailAddress("parent@example.fr"), "hash-1", "Foyer 1");

        assertThrows(
                EmailAlreadyInUseException.class,
                () -> service.registerWithNewWorkspace(new EmailAddress("PARENT@example.fr"), "hash-2", "Foyer 2"));

        assertEquals(1, users.store.size());
        assertEquals(1, workspaces.store.size());
        assertEquals(1, memberships.store.size());
    }

    @Test
    void rejectsAssigningUserToSecondWorkspace() {
        InMemoryUserRepo users = new InMemoryUserRepo();
        InMemoryWorkspaceRepo workspaces = new InMemoryWorkspaceRepo();
        InMemoryUserWorkspaceRepo memberships = new InMemoryUserWorkspaceRepo();
        DefaultIdentityRegistrationService service = new DefaultIdentityRegistrationService(
                users, workspaces, memberships, Clock.fixed(FIXED_NOW, ZoneOffset.UTC));

        RegistrationResult result = service.registerWithNewWorkspace(
                new EmailAddress("parent@example.fr"), "hash-1", "Foyer 1");

        assertThrows(
                UserAlreadyAssignedToWorkspaceException.class,
                () -> service.assignUserToWorkspace(result.user().id(), UUID.randomUUID()));
    }

    private static final class InMemoryUserRepo implements IdentityUserRepositoryPort {
        final Map<UUID, IdentityUser> store = new HashMap<>();

        @Override
        public IdentityUser save(IdentityUser user) {
            store.put(user.id(), user);
            return user;
        }

        @Override
        public Optional<IdentityUser> findById(UUID id) {
            return Optional.ofNullable(store.get(id));
        }

        @Override
        public Optional<IdentityUser> findByEmail(EmailAddress email) {
            return store.values().stream().filter(u -> u.email().equals(email)).findFirst();
        }

        @Override
        public boolean existsByEmail(EmailAddress email) {
            return store.values().stream().anyMatch(u -> u.email().equals(email));
        }
    }

    private static final class InMemoryWorkspaceRepo implements WorkspaceRepositoryPort {
        final Map<UUID, Workspace> store = new HashMap<>();

        @Override
        public Workspace save(Workspace workspace) {
            store.put(workspace.id(), workspace);
            return workspace;
        }

        @Override
        public Optional<Workspace> findById(UUID id) {
            return Optional.ofNullable(store.get(id));
        }
    }

    private static final class InMemoryUserWorkspaceRepo implements UserWorkspaceRepositoryPort {
        final Map<UUID, UserWorkspace> store = new HashMap<>();

        @Override
        public UserWorkspace save(UserWorkspace membership) {
            store.put(membership.id(), membership);
            return membership;
        }

        @Override
        public Optional<UserWorkspace> findByUserId(UUID userId) {
            return store.values().stream().filter(m -> m.userId().equals(userId)).findFirst();
        }

        @Override
        public Optional<UserWorkspace> findByUserIdAndWorkspaceId(UUID userId, UUID workspaceId) {
            return store.values().stream()
                    .filter(m -> m.userId().equals(userId) && m.workspaceId().equals(workspaceId))
                    .findFirst();
        }

        @Override
        public Optional<UserWorkspace> findActiveSessionByWorkspaceId(UUID workspaceId) {
            return store.values().stream()
                    .filter(m -> m.workspaceId().equals(workspaceId) && m.sessionId() != null)
                    .findFirst();
        }

        @Override
        public boolean existsByUserId(UUID userId) {
            return store.values().stream().anyMatch(m -> m.userId().equals(userId));
        }
    }
}
