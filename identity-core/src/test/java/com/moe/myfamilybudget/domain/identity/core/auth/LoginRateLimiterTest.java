package com.moe.myfamilybudget.domain.identity.core.auth;

import com.moe.myfamilybudget.domain.identity.api.EmailAddress;
import com.moe.myfamilybudget.domain.identity.api.auth.AuthPolicy;
import com.moe.myfamilybudget.domain.identity.api.auth.TooManyLoginAttemptsException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LoginRateLimiterTest {

    @Test
    void locksOutAfterMaxFailuresAndUnlocksAfterDuration() {
        AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-12-30T08:00:00Z"));
        Clock clock = new MutableClock(now);
        LoginRateLimiter limiter = new LoginRateLimiter(AuthPolicy.defaults(), clock);
        EmailAddress email = new EmailAddress("user@example.net");

        for (int i = 0; i < 5; i++) {
            limiter.checkAllowed(email);
            limiter.recordFailure(email);
        }

        assertThrows(TooManyLoginAttemptsException.class, () -> limiter.checkAllowed(email));

        now.set(now.get().plusSeconds(15 * 60 + 1));
        assertDoesNotThrow(() -> limiter.checkAllowed(email));
    }

    @Test
    void resetsCounterOnSuccess() {
        AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-12-30T08:00:00Z"));
        LoginRateLimiter limiter = new LoginRateLimiter(AuthPolicy.defaults(), new MutableClock(now));
        EmailAddress email = new EmailAddress("user@example.net");

        for (int i = 0; i < 4; i++) {
            limiter.recordFailure(email);
        }
        limiter.recordSuccess(email);
        limiter.recordFailure(email);
        assertDoesNotThrow(() -> limiter.checkAllowed(email));
    }

    private static final class MutableClock extends Clock {
        private final AtomicReference<Instant> ref;
        MutableClock(AtomicReference<Instant> ref) { this.ref = ref; }
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return ref.get(); }
    }
}
