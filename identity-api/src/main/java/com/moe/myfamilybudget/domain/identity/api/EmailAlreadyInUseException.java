package com.moe.myfamilybudget.domain.identity.api;

/**
 * Levée lorsqu'une tentative d'inscription vise une adresse e-mail déjà enregistrée (ID-001).
 */
public class EmailAlreadyInUseException extends RuntimeException {

    public EmailAlreadyInUseException(EmailAddress email) {
        super("L'adresse e-mail est déjà associée à un compte existant : " + email);
    }
}
