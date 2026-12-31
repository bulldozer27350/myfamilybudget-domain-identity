package com.moe.myfamilybudget.domain.identity.core.persistence;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import com.moe.myfamilybudget.domain.identity.api.auth.UserSession;
import com.moe.myfamilybudget.domain.identity.api.auth.UserSessionRepositoryPort;

@Repository
public class JpaUserSessionStore implements UserSessionRepositoryPort {

    private final SpringDataUserSessionRepository repository;

    public JpaUserSessionStore(SpringDataUserSessionRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public UserSession save(UserSession session) {
        UserSessionEntity entity = new UserSessionEntity();
        entity.setId(session.id());
        entity.setUserId(session.userId());
        entity.setTokenHash(session.tokenHash());
        entity.setCreatedAt(session.createdAt());
        entity.setLastActivityAt(session.lastActivityAt());
        entity.setExpiresAt(session.expiresAt());
        entity.setRevokedAt(session.revokedAt());
        return toDomain(repository.save(entity));
    }

    @Override
    public Optional<UserSession> findById(UUID id) {
        return repository.findById(id).map(JpaUserSessionStore::toDomain);
    }

    @Override
    public Optional<UserSession> findByTokenHash(String tokenHash) {
        return repository.findByTokenHash(tokenHash).map(JpaUserSessionStore::toDomain);
    }

    @Override
    public List<UserSession> findActiveByUserId(UUID userId) {
        Instant now = Instant.now();
        return repository.findByUserId(userId).stream()
                .filter(e -> e.getRevokedAt() == null && e.getExpiresAt().isAfter(now))
                .map(JpaUserSessionStore::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public void revokeAllByUserId(UUID userId, Instant revokedAt) {
        revoke(userId, null, revokedAt);
    }

    @Override
    @Transactional
    public void revokeAllOtherByUserId(UUID userId, UUID keepSessionId, Instant revokedAt) {
        revoke(userId, keepSessionId, revokedAt);
    }

    private void revoke(UUID userId, UUID keepSessionId, Instant revokedAt) {
        for (UserSessionEntity entity : repository.findByUserId(userId)) {
            if (entity.getRevokedAt() == null && !entity.getId().equals(keepSessionId)) {
                entity.setRevokedAt(revokedAt);
                repository.save(entity);
            }
        }
    }

    private static UserSession toDomain(UserSessionEntity e) {
        return new UserSession(e.getId(), e.getUserId(), e.getTokenHash(), e.getCreatedAt(),
                e.getLastActivityAt(), e.getExpiresAt(), e.getRevokedAt());
    }
}
