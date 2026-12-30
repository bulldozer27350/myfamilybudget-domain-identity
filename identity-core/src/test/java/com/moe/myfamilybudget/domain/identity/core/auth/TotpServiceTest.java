package com.moe.myfamilybudget.domain.identity.core.auth;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TotpServiceTest {

    @Test
    void matchesRfc6238Sha1VectorAtEpoch59() {
        // Vecteur officiel RFC 6238 (SHA-1, secret "12345678901234567890", T=59s → 287082 sur 6 chiffres)
        byte[] secret = "12345678901234567890".getBytes(StandardCharsets.US_ASCII);
        String base32 = TotpService.encodeBase32(secret);
        TotpService service = new TotpService();

        String code = service.generateCode(base32, Instant.ofEpochSecond(59));
        assertEquals("287082", code);
        assertTrue(service.verifyCode(base32, "287082", Instant.ofEpochSecond(59), 1));
        assertTrue(service.verifyCode(base32, "287082", Instant.ofEpochSecond(89), 1));
        assertFalse(service.verifyCode(base32, "287082", Instant.ofEpochSecond(180), 1));
    }

    @Test
    void buildsValidOtpAuthUri() {
        TotpService service = new TotpService();
        String secret = service.generateSecretBase32();
        String uri = service.buildOtpAuthUri("MyFamilyBudget", "alice@example.fr", secret);

        assertTrue(uri.startsWith("otpauth://totp/"));
        assertTrue(uri.contains("secret=" + secret));
        assertTrue(uri.contains("issuer=MyFamilyBudget"));
    }
}
