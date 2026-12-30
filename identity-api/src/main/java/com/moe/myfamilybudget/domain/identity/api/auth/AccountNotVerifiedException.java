package com.moe.myfamilybudget.domain.identity.api.auth;

public class AccountNotVerifiedException extends RuntimeException {
    public AccountNotVerifiedException() {
        super("L'adresse e-mail de ce compte n'a pas encore été validée.");
    }
}
