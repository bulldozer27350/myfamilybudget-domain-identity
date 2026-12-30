package com.moe.myfamilybudget.domain.identity.api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EmailAddressTest {

    @Test
    void normalizesCaseAndSurroundingWhitespace() {
        EmailAddress email = new EmailAddress("  Jean.Dupont@Example.FR  ");
        assertEquals("jean.dupont@example.fr", email.value());
        assertEquals("jean.dupont@example.fr", email.toString());
    }

    @Test
    void treatsDifferentCasingAsEqual() {
        assertEquals(new EmailAddress("Alice@Mfb.fr"), new EmailAddress("alice@mfb.fr"));
    }

    @Test
    void rejectsNull() {
        assertThrows(NullPointerException.class, () -> new EmailAddress(null));
    }

    @Test
    void rejectsInvalidFormats() {
        for (String invalid : new String[]{"", "   ", "sansarobase", "@domaine.fr", "user@", "a@b@c.fr", "a b@c.fr"}) {
            assertThrows(IllegalArgumentException.class, () -> new EmailAddress(invalid),
                    "Devrait rejeter : " + invalid);
        }
    }
}
