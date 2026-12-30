package com.moe.myfamilybudget.domain.identity.core.auth;

import com.moe.myfamilybudget.domain.identity.api.auth.ActionToken;
import com.moe.myfamilybudget.domain.identity.api.auth.ActionTokenRepositoryPort;
import com.moe.myfamilybudget.domain.identity.api.auth.AuthPolicy;
import com.moe.myfamilybudget.domain.identity.api.auth.InvalidOrExpiredTokenException;
import com.moe.myfamilybudget.domain.identity.api.auth.TokenType;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Émission et consommation à usage unique des jetons de validation d'e-mail
 * et de réinitialisation de mot de passe (AUTH-001, AUTH-002).
 */
public class ActionTokenService {

    private final ActionTokenRepositoryPort repository;
    private final OpaqueTokenService tokenService;
    private final AuthPolicy policy;
    private final Clock clock;

    public ActionTokenService(
            ActionTokenRepositoryPort repository,
            OpaqueTokenService tokenService,
            AuthPolicy policy,
            Clock clock) {
        this.repository = repository;
        this.tokenService = tokenService;
        this.policy = policy;
        this.clock = clock;
    }

    public String issueToken(UUID userId, TokenType type) {
        Instant now = clock.instant();
        // Une nouvelle demande invalide immédiatement les anciens jetons du même type.
        repository.invalidateActiveTokens(userId, type, now);

        String rawToken = tokenService.generateRawToken();
        Duration ttl = type == TokenType.EMAIL_VERIFICATION
                ? policy.emailVerificationTtl()
                : policy.passwordResetTtl();

        repository.save(new ActionToken(
                UUID.randomUUID(),
                userId,
                type,
                tokenService.hash(rawToken),
                now.plus(ttl),
                null,
                now));
        return rawToken;
    }

    public ActionToken consumeToken(String rawToken, TokenType type) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new InvalidOrExpiredTokenException();
        }
        Instant now = clock.instant();
        String tokenHash = tokenService.hash(rawToken);
        ActionToken token = repository.findByTokenHashAndType(tokenHash, type)
                .orElseThrow(InvalidOrExpiredTokenException::new);

        if (token.isConsumed() || token.isExpired(now)) {
            throw new InvalidOrExpiredTokenException();
        }

        return repository.save(new ActionToken(
                token.id(),
                token.userId(),
                token.type(),
                token.tokenHash(),
                token.expiresAt(),
                now,
                token.createdAt()));
    }
}
