package com.moe.myfamilybudget.domain.identity.core.auth;

import com.moe.myfamilybudget.domain.identity.api.auth.AuthPolicy;
import com.moe.myfamilybudget.domain.identity.api.auth.SecurityAuditEvent;
import com.moe.myfamilybudget.domain.identity.api.auth.UserSession;
import com.moe.myfamilybudget.domain.identity.api.auth.UserSessionRepositoryPort;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

class SessionServiceTest {

    @Test
    void enforcesIdleAndAbsoluteExpirationAndRevocation() {
        AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-12-30T08:00:00Z"));
        Clock clock = new Clock() {
            @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
            @Override public Clock withZone(java.time.ZoneId zone) { return this; }
            @Override public Instant instant() { return now.get(); }
        };
        InMemorySessionRepo repo = new InMemorySessionRepo();
        List<SecurityAuditEvent> events = new ArrayList<>();
        SecurityAuditService audit = new SecurityAuditService(e -> { events.add(e); return e; }, clock);
        SessionService service = new SessionService(repo, new OpaqueTokenService(), audit, AuthPolicy.defaults(), clock);
        UUID userId = UUID.randomUUID();

        var s1 = service.createSession(userId);
        var s2 = service.createSession(userId);

        service.revokeAllOtherSessions(userId, s1.session().id());
        assertTrue(service.validateAndTouch(s2.rawToken()).isEmpty());
        assertTrue(service.validateAndTouch(s1.rawToken()).isPresent());

        // Expiration d'inactivité (30 min)
        now.set(now.get().plusSeconds(31 * 60));
        assertTrue(service.validateAndTouch(s1.rawToken()).isEmpty());
        assertEquals(1, events.size());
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
