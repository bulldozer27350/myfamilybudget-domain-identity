package com.moe.myfamilybudget.domain.identity.api.auth;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserSessionRepositoryPort {

    UserSession save(UserSession session);

    Optional<UserSession> findById(UUID id);

    Optional<UserSession> findByTokenHash(String tokenHash);

    List<UserSession> findActiveByUserId(UUID userId);

    void revokeAllByUserId(UUID userId, Instant revokedAt);

    void revokeAllOtherByUserId(UUID userId, UUID keepSessionId, Instant revokedAt);
}
