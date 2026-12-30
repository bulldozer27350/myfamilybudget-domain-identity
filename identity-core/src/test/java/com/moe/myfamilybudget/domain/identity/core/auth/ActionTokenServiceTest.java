package com.moe.myfamilybudget.domain.identity.core.auth;

import com.moe.myfamilybudget.domain.identity.api.auth.ActionToken;
import com.moe.myfamilybudget.domain.identity.api.auth.ActionTokenRepositoryPort;
import com.moe.myfamilybudget.domain.identity.api.auth.AuthPolicy;
import com.moe.myfamilybudget.domain.identity.api.auth.InvalidOrExpiredTokenException;
import com.moe.myfamilybudget.domain.identity.api.auth.TokenType;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ActionTokenServiceTest {

    @Test
    void enforcesSingleUseExpirationAndInvalidatesPreviousTokens() {
        AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-12-30T08:00:00Z"));
        Clock clock = new Clock() {
            @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
            @Override public Clock withZone(java.time.ZoneId zone) { return this; }
            @Override public Instant instant() { return now.get(); }
        };
        InMemoryTokenRepo repo = new InMemoryTokenRepo();
        ActionTokenService service = new ActionTokenService(
                repo, new OpaqueTokenService(), AuthPolicy.defaults(), clock);
        UUID userId = UUID.randomUUID();

        String first = service.issueToken(userId, TokenType.EMAIL_VERIFICATION);
        String second = service.issueToken(userId, TokenType.EMAIL_VERIFICATION);

        assertThrows(InvalidOrExpiredTokenException.class,
                () -> service.consumeToken(first, TokenType.EMAIL_VERIFICATION));

        ActionToken consumed = service.consumeToken(second, TokenType.EMAIL_VERIFICATION);
        assertEquals(userId, consumed.userId());
        assertTrue(consumed.isConsumed());

        assertThrows(InvalidOrExpiredTokenException.class,
                () -> service.consumeToken(second, TokenType.EMAIL_VERIFICATION));

        String reset = service.issueToken(userId, TokenType.PASSWORD_RESET);
        now.set(now.get().plusSeconds(3601));
        assertThrows(InvalidOrExpiredTokenException.class,
                () -> service.consumeToken(reset, TokenType.PASSWORD_RESET));
    }

    private static final class InMemoryTokenRepo implements ActionTokenRepositoryPort {
        final Map<UUID, ActionToken> store = new HashMap<>();

        @Override public ActionToken save(ActionToken token) { store.put(token.id(), token); return token; }

        @Override public Optional<ActionToken> findByTokenHashAndType(String tokenHash, TokenType type) {
            return store.values().stream()
                    .filter(t -> t.tokenHash().equals(tokenHash) && t.type() == type)
                    .findFirst();
        }

        @Override public void invalidateActiveTokens(UUID userId, TokenType type, Instant consumedAt) {
            store.replaceAll((id, t) -> (t.userId().equals(userId) && t.type() == type && !t.isConsumed())
                    ? new ActionToken(t.id(), t.userId(), t.type(), t.tokenHash(), t.expiresAt(), consumedAt, t.createdAt())
                    : t);
        }
    }
}
