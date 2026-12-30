package com.moe.myfamilybudget.domain.identity.api.invitation;

public class InvitationLimitExceededException extends RuntimeException {
    public InvitationLimitExceededException() {
        super("La limite d'invitations autorisées pour ce Workspace sur 24 heures est atteinte.");
    }
}
