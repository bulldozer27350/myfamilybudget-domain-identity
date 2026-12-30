package com.moe.myfamilybudget.domain.identity.api.auth;

public class TooManyLoginAttemptsException extends RuntimeException {
    public TooManyLoginAttemptsException() {
        super("Trop de tentatives de connexion. Veuillez réessayer plus tard.");
    }
}
