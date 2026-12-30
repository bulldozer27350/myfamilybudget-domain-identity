package com.moe.myfamilybudget.domain.identity.core.auth;

import com.moe.myfamilybudget.domain.identity.api.auth.WeakPasswordException;
import java.util.Locale;
import java.util.Set;

/**
 * Politique de robustesse des mots de passe (AUTH-001).
 */
public final class PasswordPolicyValidator {

    private static final int MIN_LENGTH = 12;
    private static final Set<String> COMMON_PASSWORDS = Set.of(
            "password1234!", "azerty123456!", "qwerty123456!", "myfamilybudget!", "1234567890ab!");

    private PasswordPolicyValidator() {
    }

    public static void validate(String rawPassword) {
        if (rawPassword == null || rawPassword.length() < MIN_LENGTH) {
            throw new WeakPasswordException(
                    "Le mot de passe doit contenir au moins " + MIN_LENGTH + " caractères.");
        }
        boolean hasLower = false;
        boolean hasUpper = false;
        boolean hasDigit = false;
        boolean hasSpecial = false;
        for (char c : rawPassword.toCharArray()) {
            if (Character.isLowerCase(c)) {
                hasLower = true;
            } else if (Character.isUpperCase(c)) {
                hasUpper = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            } else if (!Character.isWhitespace(c)) {
                hasSpecial = true;
            }
        }
        if (!(hasLower && hasUpper && hasDigit && hasSpecial)) {
            throw new WeakPasswordException(
                    "Le mot de passe doit contenir une minuscule, une majuscule, un chiffre et un caractère spécial.");
        }
        if (COMMON_PASSWORDS.contains(rawPassword.toLowerCase(Locale.ROOT))) {
            throw new WeakPasswordException("Ce mot de passe est trop courant.");
        }
    }
}
