package com.moe.myfamilybudget.domain.identity.api.auth;


public class MfaRequiredException extends RuntimeException {
    public MfaRequiredException() {
        super("Un code de double authentification est requis.");
    }
}
