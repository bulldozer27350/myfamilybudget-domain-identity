package com.moe.myfamilybudget.domain.identity.api.auth;

public class WeakPasswordException extends RuntimeException {
    public WeakPasswordException(String message) {
        super(message);
    }
}
