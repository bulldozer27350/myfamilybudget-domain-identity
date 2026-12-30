package com.moe.myfamilybudget.domain.identity.api.auth;

/**
 * Port de hashage de mot de passe permettant une migration transparente d'algorithme
 * via préfixe (ex. {@code {argon2}...}) lors de la connexion (AUTH-001).
 */
public interface PasswordHasherPort {

    String hash(String rawPassword);

    boolean matches(String rawPassword, String encodedHash);

    boolean needsRehash(String encodedHash);
}
