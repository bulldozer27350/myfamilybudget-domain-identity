package com.moe.myfamilybudget.domain.identity.api.auth;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface ActionTokenRepositoryPort {

    ActionToken save(ActionToken token);

    Optional<ActionToken> findByTokenHashAndType(String tokenHash, TokenType type);

    void invalidateActiveTokens(UUID userId, TokenType type, Instant consumedAt);
}
