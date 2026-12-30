package com.moe.myfamilybudget.domain.identity.api;

import java.util.Locale;
import java.util.Objects;

/**
 * Adresse e-mail normalisée (trim + minuscules) garantissant une comparaison
 * et une unicité indépendantes de la casse (ID-001).
 */
public record EmailAddress(String value) {

    public EmailAddress {
        Objects.requireNonNull(value, "L'adresse e-mail est obligatoire");
        String normalized = value.strip().toLowerCase(Locale.ROOT);
        int atIndex = normalized.indexOf('@');
        if (normalized.isEmpty()
                || normalized.contains(" ")
                || atIndex <= 0
                || atIndex != normalized.lastIndexOf('@')
                || atIndex == normalized.length() - 1) {
            throw new IllegalArgumentException("Adresse e-mail invalide : " + value);
        }
        value = normalized;
    }

    @Override
    public String toString() {
        return value;
    }
}
