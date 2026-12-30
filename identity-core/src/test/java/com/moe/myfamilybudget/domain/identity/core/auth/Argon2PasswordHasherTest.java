package com.moe.myfamilybudget.domain.identity.core.auth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Argon2PasswordHasherTest {

    @Test
    void hashesWithArgon2PrefixAndVerifiesPassword() {
        Argon2PasswordHasher hasher = new Argon2PasswordHasher();
        String hash1 = hasher.hash("MonSuperMotDePasse#2026");
        String hash2 = hasher.hash("MonSuperMotDePasse#2026");

        assertTrue(hash1.startsWith("{argon2}$argon2id$v=19$"));
        assertNotEquals(hash1, hash2);
        assertTrue(hasher.matches("MonSuperMotDePasse#2026", hash1));
        assertFalse(hasher.matches("MauvaisMotDePasse#2026", hash1));
        assertFalse(hasher.needsRehash(hash1));
    }

    @Test
    void flagsLegacyPrefixOrWeakerParametersForTransparentRehash() {
        Argon2PasswordHasher hasher = new Argon2PasswordHasher();
        assertTrue(hasher.needsRehash("{bcrypt}$2a$12$abcdef"));
        assertTrue(hasher.needsRehash("{argon2}$argon2id$v=19$m=4096,t=1,p=1$c2FsdA$aGFzaA"));
    }
}
