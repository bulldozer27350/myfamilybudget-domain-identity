package com.moe.myfamilybudget.domain.identity.api.invitation;

public class InvalidInvitationException extends RuntimeException {
    public InvalidInvitationException() {
        super("L'invitation est invalide, expirée, révoquée ou déjà utilisée.");
    }
}
