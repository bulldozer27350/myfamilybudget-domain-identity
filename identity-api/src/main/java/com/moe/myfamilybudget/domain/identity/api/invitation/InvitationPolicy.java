package com.moe.myfamilybudget.domain.identity.api.invitation;

import java.time.Duration;
import java.util.Objects;

/**
 * Politique d'expiration et de quota journalier des invitations (INV-001).
 */
public record InvitationPolicy(
        Duration ttl,
        int maxPerWindow,
        Duration rateWindow
) {
    public InvitationPolicy {
        Objects.requireNonNull(ttl, "ttl est obligatoire");
        Objects.requireNonNull(rateWindow, "rateWindow est obligatoire");
        if (maxPerWindow <= 0) {
            throw new IllegalArgumentException("maxPerWindow doit être > 0");
        }
    }

    public static InvitationPolicy defaults() {
        return new InvitationPolicy(Duration.ofDays(7), 2, Duration.ofHours(24));
    }
}
