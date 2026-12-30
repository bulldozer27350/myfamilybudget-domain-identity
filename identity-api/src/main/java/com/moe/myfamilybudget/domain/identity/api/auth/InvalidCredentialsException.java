package com.moe.myfamilybudget.domain.identity.api.auth;

/** Message volontairement générique pour empêcher l'énumération des comptes (AUTH-001). */
public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException() {
        super("Identifiants invalides.");
    }
}
