package com.moe.myfamilybudget.domain.identity.api.auth;

/**
 * Types d'événements de sécurité journalisés (AUTH-005).
 */
public enum SecurityEventType {
    LOGIN_SUCCESS,
    LOGIN_FAILURE,
    LOGIN_THROTTLED,
    LOGOUT,
    SESSION_REVOKED,
    ALL_OTHER_SESSIONS_REVOKED,
    EMAIL_VERIFIED,
    PASSWORD_CHANGED,
    EMAIL_CHANGED,
    MFA_ENABLED,
    MFA_DISABLED,
    MFA_RECOVERY_CODE_USED,
    WORKSPACE_SESSION_CLAIMED,
    WORKSPACE_SESSION_REPLACED,
    WORKSPACE_SESSION_RELEASED
}
