package com.moe.myfamilybudget.domain.identity.api.lifecycle;

import java.time.Duration;
import java.util.Objects;

/**
 * Politique de cycle de vie conforme aux recommandations CNIL / RGPD (24 mois d'inactivité).
 */
public record LifecyclePolicy(
        Duration deletionGracePeriod,
        int firstReminderMonths,
        int secondReminderMonths,
        int finalWarningMonths,
        int inactiveDeletionMonths
) {
    public LifecyclePolicy {
        Objects.requireNonNull(deletionGracePeriod, "deletionGracePeriod est obligatoire");
        if (firstReminderMonths <= 0
                || secondReminderMonths <= firstReminderMonths
                || finalWarningMonths <= secondReminderMonths
                || inactiveDeletionMonths <= finalWarningMonths) {
            throw new IllegalArgumentException("Les seuils d'inactivité doivent être strictement croissants.");
        }
    }

    public static LifecyclePolicy defaults() {
        return new LifecyclePolicy(Duration.ofDays(7), 4, 8, 23, 24);
    }
}
