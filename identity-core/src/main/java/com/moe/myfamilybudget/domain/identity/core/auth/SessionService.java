package com.moe.myfamilybudget.domain.identity.core.auth;

import com.moe.myfamilybudget.domain.identity.api.auth.AuthPolicy;
import com.moe.myfamilybudget.domain.identity.api.auth.SecurityEventType;
import com.moe.myfamilybudget.domain.identity.api.auth.UserSession;
import com.moe.myfamilybudget.domain.identity.api.auth.UserSessionRepositoryPort;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Gestion des sessions opaques stockées hashées (inactivité + expiration absolue + révocation ; AUTH-003, AUTH-005).
 */
public class SessionService {

    private final UserSessionRepositoryPort repository;
    private final OpaqueTokenService tokenService;
    private final SecurityAuditService auditService;
    private final AuthPolicy policy;
    private final Clock clock;

    public SessionService(
            UserSessionRepositoryPort repository,
            OpaqueTokenService tokenService,
            SecurityAuditService auditService,
            AuthPolicy policy,
            Clock clock) {
        this.repository = repository;
        this.tokenService = tokenService;
        this.auditService = auditService;
        this.policy = policy;
        this.clock = clock;
    }

    public IssuedSession createSession(UUID userId) {
        Instant now = clock.instant();
        String rawToken = tokenService.generateRawToken();
        UserSession session = repository.save(new UserSession(
                UUID.randomUUID(),
                userId,
                tokenService.hash(rawToken),
                now,
                now,
                now.plus(policy.absoluteSessionTimeout()),
                null));
        return new IssuedSession(session, rawToken);
    }

    public Optional<UserSession> validateAndTouch(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return Optional.empty();
        }
        Instant now = clock.instant();
        Optional<UserSession> found = repository.findByTokenHash(tokenService.hash(rawToken));
        if (found.isEmpty()) {
            return Optional.empty();
        }
        UserSession session = found.get();
        boolean idleExpired = !now.isBefore(session.lastActivityAt().plus(policy.idleSessionTimeout()));
        boolean absoluteExpired = !now.isBefore(session.expiresAt());
        if (session.isRevoked() || idleExpired || absoluteExpired) {
            return Optional.empty();
        }
        return Optional.of(repository.save(new UserSession(
                session.id(),
                session.userId(),
                session.tokenHash(),
                session.createdAt(),
                now,
                session.expiresAt(),
                null)));
    }

    public void logout(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        repository.findByTokenHash(tokenService.hash(rawToken)).ifPresent(session -> {
            if (!session.isRevoked()) {
                repository.save(new UserSession(
                        session.id(),
                        session.userId(),
                        session.tokenHash(),
                        session.createdAt(),
                        session.lastActivityAt(),
                        session.expiresAt(),
                        clock.instant()));
                auditService.record(session.userId(), SecurityEventType.LOGOUT, null);
            }
        });
    }

    public void revokeAllOtherSessions(UUID userId, UUID keepSessionId) {
        repository.revokeAllOtherByUserId(userId, keepSessionId, clock.instant());
        auditService.record(userId, SecurityEventType.ALL_OTHER_SESSIONS_REVOKED, null);
    }

    public void revokeAllSessions(UUID userId) {
        repository.revokeAllByUserId(userId, clock.instant());
        auditService.record(userId, SecurityEventType.SESSION_REVOKED, "all");
    }

    public record IssuedSession(UserSession session, String rawToken) {
    }
}
