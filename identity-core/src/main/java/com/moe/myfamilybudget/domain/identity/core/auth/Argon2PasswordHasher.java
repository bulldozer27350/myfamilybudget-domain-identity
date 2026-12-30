package com.moe.myfamilybudget.domain.identity.core.auth;

import com.moe.myfamilybudget.domain.identity.api.auth.PasswordHasherPort;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Objects;
import org.bouncycastle.crypto.generators.Argon2BytesGenerator;
import org.bouncycastle.crypto.params.Argon2Parameters;

/**
 * Hashage de mot de passe {@code Argon2id} (recommandation OWASP) avec préfixe
 * {@code {argon2}} permettant une migration transparente lors de la connexion (AUTH-001).
 *
 * <p>Format stocké : {@code {argon2}$argon2id$v=19$m=<memKb>,t=<iter>,p=<par>$<saltB64>$<hashB64>}.</p>
 */
public class Argon2PasswordHasher implements PasswordHasherPort {

    private static final String PREFIX = "{argon2}$argon2id$v=19$";
    private static final int SALT_LENGTH = 16;
    private static final int HASH_LENGTH = 32;
    private static final int DEFAULT_MEMORY_KB = 19_456;
    private static final int DEFAULT_ITERATIONS = 2;
    private static final int DEFAULT_PARALLELISM = 1;

    private final int memoryKb;
    private final int iterations;
    private final int parallelism;
    private final SecureRandom secureRandom = new SecureRandom();

    public Argon2PasswordHasher() {
        this(DEFAULT_MEMORY_KB, DEFAULT_ITERATIONS, DEFAULT_PARALLELISM);
    }

    public Argon2PasswordHasher(int memoryKb, int iterations, int parallelism) {
        this.memoryKb = memoryKb;
        this.iterations = iterations;
        this.parallelism = parallelism;
    }

    @Override
    public String hash(String rawPassword) {
        Objects.requireNonNull(rawPassword, "rawPassword est obligatoire");
        byte[] salt = new byte[SALT_LENGTH];
        secureRandom.nextBytes(salt);
        byte[] digest = derive(rawPassword, salt, memoryKb, iterations, parallelism, HASH_LENGTH);
        Base64.Encoder encoder = Base64.getEncoder().withoutPadding();
        return PREFIX + "m=" + memoryKb + ",t=" + iterations + ",p=" + parallelism
                + "$" + encoder.encodeToString(salt)
                + "$" + encoder.encodeToString(digest);
    }

    @Override
    public boolean matches(String rawPassword, String encodedHash) {
        if (rawPassword == null || encodedHash == null || !encodedHash.startsWith(PREFIX)) {
            return false;
        }
        String[] parts = encodedHash.substring(PREFIX.length()).split("\\$");
        if (parts.length != 3) {
            return false;
        }
        try {
            int[] params = parseParams(parts[0]);
            Base64.Decoder decoder = Base64.getDecoder();
            byte[] salt = decoder.decode(parts[1]);
            byte[] expected = decoder.decode(parts[2]);
            byte[] actual = derive(rawPassword, salt, params[0], params[1], params[2], expected.length);
            return MessageDigest.isEqual(expected, actual);
        } catch (RuntimeException ex) {
            return false;
        }
    }

    @Override
    public boolean needsRehash(String encodedHash) {
        if (encodedHash == null || !encodedHash.startsWith(PREFIX)) {
            return true;
        }
        String[] parts = encodedHash.substring(PREFIX.length()).split("\\$");
        if (parts.length != 3) {
            return true;
        }
        try {
            int[] params = parseParams(parts[0]);
            return params[0] < memoryKb || params[1] < iterations || params[2] != parallelism;
        } catch (RuntimeException ex) {
            return true;
        }
    }

    private static int[] parseParams(String spec) {
        int m = -1;
        int t = -1;
        int p = -1;
        for (String item : spec.split(",")) {
            if (item.startsWith("m=")) {
                m = Integer.parseInt(item.substring(2));
            } else if (item.startsWith("t=")) {
                t = Integer.parseInt(item.substring(2));
            } else if (item.startsWith("p=")) {
                p = Integer.parseInt(item.substring(2));
            }
        }
        if (m <= 0 || t <= 0 || p <= 0) {
            throw new IllegalArgumentException("Paramètres Argon2id invalides");
        }
        return new int[]{m, t, p};
    }

    private static byte[] derive(
            String password, byte[] salt, int memoryKb, int iterations, int parallelism, int length) {
        Argon2Parameters parameters = new Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
                .withVersion(Argon2Parameters.ARGON2_VERSION_13)
                .withSalt(salt)
                .withMemoryAsKB(memoryKb)
                .withIterations(iterations)
                .withParallelism(parallelism)
                .build();
        Argon2BytesGenerator generator = new Argon2BytesGenerator();
        generator.init(parameters);
        byte[] output = new byte[length];
        generator.generateBytes(password.getBytes(StandardCharsets.UTF_8), output);
        return output;
    }
}
