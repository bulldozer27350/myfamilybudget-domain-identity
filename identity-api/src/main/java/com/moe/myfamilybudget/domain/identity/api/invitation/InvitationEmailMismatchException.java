package com.moe.myfamilybudget.domain.identity.api.invitation;

public class InvitationEmailMismatchException extends RuntimeException {
    public InvitationEmailMismatchException() {
        super("L'adresse e-mail saisie ne correspond pas à l'adresse visée par l'invitation.");
    }
}
