package com.moe.myfamilybudget.domain.identity.core.auth;

import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Implémentation Java pure de TOTP (RFC 6238, HMAC-SHA1, 6 chiffres, pas de 30 s)
 * avec encodage Base32 RFC 4648 (AUTH-004).
 */
public final class TotpService {

    private static final String BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final int SECRET_BYTES = 20;
    private static final long STEP_SECONDS = 30L;
    private static final int DIGITS = 6;
    private static final int MODULO = 1_000_000;

    private final SecureRandom secureRandom = new SecureRandom();

    public String generateSecretBase32() {
        byte[] bytes = new byte[SECRET_BYTES];
        secureRandom.nextBytes(bytes);
        return encodeBase32(bytes);
    }

    public String buildOtpAuthUri(String issuer, String accountLabel, String secretBase32) {
        String encodedIssuer = urlEncode(issuer);
        String encodedLabel = urlEncode(issuer + ":" + accountLabel);
        return "otpauth://totp/" + encodedLabel
                + "?secret=" + secretBase32
                + "&issuer=" + encodedIssuer
                + "&algorithm=SHA1&digits=" + DIGITS + "&period=" + STEP_SECONDS;
    }

    public String generateCode(String secretBase32, Instant instant) {
        long counter = Math.floorDiv(instant.getEpochSecond(), STEP_SECONDS);
        return generateCodeForCounter(decodeBase32(secretBase32), counter);
    }

    public boolean verifyCode(String secretBase32, String code, Instant now, int allowedWindowSteps) {
        if (secretBase32 == null || code == null || code.length() != DIGITS) {
            return false;
        }
        byte[] secret = decodeBase32(secretBase32);
        byte[] expectedBytes = code.getBytes(StandardCharsets.UTF_8);
        long currentCounter = Math.floorDiv(now.getEpochSecond(), STEP_SECONDS);
        boolean matched = false;
        for (int delta = -allowedWindowSteps; delta <= allowedWindowSteps; delta++) {
            String candidate = generateCodeForCounter(secret, currentCounter + delta);
            if (MessageDigest.isEqual(expectedBytes, candidate.getBytes(StandardCharsets.UTF_8))) {
                matched = true;
            }
        }
        return matched;
    }

    static String generateCodeForCounter(byte[] secret, long counter) {
        byte[] data = ByteBuffer.allocate(Long.BYTES).putLong(counter).array();
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(secret, "HmacSHA1"));
            byte[] hmac = mac.doFinal(data);
            int offset = hmac[hmac.length - 1] & 0x0F;
            int binary = ((hmac[offset] & 0x7F) << 24)
                    | ((hmac[offset + 1] & 0xFF) << 16)
                    | ((hmac[offset + 2] & 0xFF) << 8)
                    | (hmac[offset + 3] & 0xFF);
            int otp = binary % MODULO;
            return String.format("%0" + DIGITS + "d", otp);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Calcul TOTP impossible", e);
        }
    }

    static String encodeBase32(byte[] data) {
        StringBuilder out = new StringBuilder((data.length * 8 + 4) / 5);
        int buffer = 0;
        int bitsLeft = 0;
        for (byte b : data) {
            buffer = (buffer << 8) | (b & 0xFF);
            bitsLeft += 8;
            while (bitsLeft >= 5) {
                out.append(BASE32_ALPHABET.charAt((buffer >> (bitsLeft - 5)) & 0x1F));
                bitsLeft -= 5;
            }
        }
        if (bitsLeft > 0) {
            out.append(BASE32_ALPHABET.charAt((buffer << (5 - bitsLeft)) & 0x1F));
        }
        return out.toString();
    }

    static byte[] decodeBase32(String encoded) {
        String clean = encoded.strip().replace("=", "").replace(" ", "").toUpperCase();
        int totalBytes = clean.length() * 5 / 8;
        byte[] result = new byte[totalBytes];
        int buffer = 0;
        int bitsLeft = 0;
        int index = 0;
        for (char c : clean.toCharArray()) {
            int val = BASE32_ALPHABET.indexOf(c);
            if (val < 0) {
                throw new IllegalArgumentException("Caractère Base32 invalide : " + c);
            }
            buffer = (buffer << 5) | val;
            bitsLeft += 5;
            if (bitsLeft >= 8) {
                result[index++] = (byte) ((buffer >> (bitsLeft - 8)) & 0xFF);
                bitsLeft -= 8;
            }
        }
        return result;
    }

    private static String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
