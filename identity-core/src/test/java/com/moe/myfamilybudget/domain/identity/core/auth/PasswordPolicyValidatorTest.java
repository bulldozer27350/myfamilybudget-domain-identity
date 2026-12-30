package com.moe.myfamilybudget.domain.identity.core.auth;

import com.moe.myfamilybudget.domain.identity.api.auth.WeakPasswordException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PasswordPolicyValidatorTest {

    @Test
    void acceptsStrongPassword() {
        assertDoesNotThrow(() -> PasswordPolicyValidator.validate("Foyer#Budget2026"));
    }

    @Test
    void rejectsWeakOrCommonPasswords() {
        assertThrows(WeakPasswordException.class, () -> PasswordPolicyValidator.validate("Short1!"));
        assertThrows(WeakPasswordException.class, () -> PasswordPolicyValidator.validate("toutenminuscules1!"));
        assertThrows(WeakPasswordException.class, () -> PasswordPolicyValidator.validate("TOUTENMAJUSCULES1!"));
        assertThrows(WeakPasswordException.class, () -> PasswordPolicyValidator.validate("SansChiffre!!Aa"));
        assertThrows(WeakPasswordException.class, () -> PasswordPolicyValidator.validate("SansSpecial123Aa"));
        assertThrows(WeakPasswordException.class, () -> PasswordPolicyValidator.validate("Password1234!"));
    }
}
