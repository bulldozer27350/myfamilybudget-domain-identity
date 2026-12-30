package com.moe.myfamilybudget.domain.identity.api.lifecycle;

/**
 * Étapes du cycle d'inactivité RGPD/CNIL (LIFE-001, art. 5.1.e RGPD).
 */
public enum InactivityReminderStage {
    NONE,
    REMINDER_4M,
    REMINDER_8M,
    FINAL_WARNING_23M,
    DELETION_TRIGGERED_24M
}
