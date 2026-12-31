package com.moe.myfamilybudget.domain.identity.core.persistence;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import java.time.Instant;
import java.util.Optional;
import com.moe.myfamilybudget.domain.identity.api.auth.ActionToken;
import com.moe.myfamilybudget.domain.identity.api.auth.ActionTokenRepositoryPort;
import com.moe.myfamilybudget.domain.identity.api.auth.TokenType;

@Repository
public class JpaActionTokenStore implements ActionTokenRepositoryPort {

    private final SpringDataActionTokenRepository repository;

    public JpaActionTokenStore(SpringDataActionTokenRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public ActionToken save(ActionToken token) {
        ActionTokenEntity entity = new ActionTokenEntity();
        entity.setId(token.id());
        entity.setUserId(token.userId());
        entity.setType(token.type());
        entity.setTokenHash(token.tokenHash());
        entity.setExpiresAt(token.expiresAt());
        entity.setConsumedAt(token.consumedAt());
        entity.setCreatedAt(token.createdAt());
        return toDomain(repository.save(entity));
    }

    @Override
    public Optional<ActionToken> findByTokenHashAndType(String tokenHash, TokenType type) {
        return repository.findByTokenHashAndType(tokenHash, type).map(JpaActionTokenStore::toDomain);
    }

    @Override
    @Transactional
    public void invalidateActiveTokens(UUID userId, TokenType type, Instant consumedAt) {
        for (ActionTokenEntity entity : repository.findByUserIdAndType(userId, type)) {
            if (entity.getConsumedAt() == null) {
                entity.setConsumedAt(consumedAt);
                repository.save(entity);
            }
        }
    }

    private static ActionToken toDomain(ActionTokenEntity e) {
        return new ActionToken(e.getId(), e.getUserId(), e.getType(), e.getTokenHash(),
                e.getExpiresAt(), e.getConsumedAt(), e.getCreatedAt());
    }
}
