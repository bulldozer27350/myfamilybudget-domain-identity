package com.moe.myfamilybudget.domain.identity.core.auth;

import com.moe.myfamilybudget.domain.identity.api.EmailAddress;
import com.moe.myfamilybudget.domain.identity.api.auth.AuthPolicy;
import com.moe.myfamilybudget.domain.identity.api.auth.TooManyLoginAttemptsException;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limitation de débit en mémoire par adresse e-mail normalisée contre les tentatives
 * de connexion répétées (AUTH-001).
 */
public class LoginRateLimiter {

    private final AuthPolicy policy;
    private final Clock clock;
    private final Map<String, AttemptState> attemptsByEmail = new ConcurrentHashMap<>();

    public LoginRateLimiter(AuthPolicy policy, Clock clock) {
        this.policy = policy;
        this.clock = clock;
    }

    public void checkAllowed(EmailAddress email) {
        AttemptState state = attemptsByEmail.get(email.value());
        if (state == null) {
            return;
        }
        Instant now = clock.instant();
        if (state.lockedUntil != null && now.isBefore(state.lockedUntil)) {
            throw new TooManyLoginAttemptsException();
        }
        if (state.lockedUntil != null) {
            attemptsByEmail.remove(email.value());
        }
    }

    public void recordFailure(EmailAddress email) {
        Instant now = clock.instant();
        attemptsByEmail.compute(email.value(), (key, current) -> {
            int failures = (current == null || (current.lockedUntil != null && !now.isBefore(current.lockedUntil)))
                    ? 1
                    : current.failures + 1;
            Instant lockedUntil = failures >= policy.maxFailedAttempts()
                    ? now.plus(policy.lockoutDuration())
                    : null;
            return new AttemptState(failures, lockedUntil);
        });
    }

    public void recordSuccess(EmailAddress email) {
        attemptsByEmail.remove(email.value());
    }

    private record AttemptState(int failures, Instant lockedUntil) {
    }
}
