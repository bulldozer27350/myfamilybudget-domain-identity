package com.moe.myfamilybudget.domain.identity.api.auth;

public class InvalidOrExpiredTokenException extends RuntimeException {
    public InvalidOrExpiredTokenException() {
        super("Le lien ou le jeton est invalide, expiré ou déjà utilisé.");
    }
}
