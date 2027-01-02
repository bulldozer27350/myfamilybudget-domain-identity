package com.moe.myfamilybudget.domain.identity.core.auth;

import java.util.Optional;
import java.util.UUID;
import com.moe.myfamilybudget.domain.identity.api.EmailAddress;
import com.moe.myfamilybudget.domain.identity.api.IdentityUser;
import com.moe.myfamilybudget.domain.identity.api.IdentityUserRepositoryPort;
import com.moe.myfamilybudget.domain.identity.api.auth.ActionToken;
import com.moe.myfamilybudget.domain.identity.api.auth.InvalidOrExpiredTokenException;
import com.moe.myfamilybudget.domain.identity.api.auth.PasswordHasherPort;
import com.moe.myfamilybudget.domain.identity.api.auth.SecurityEventType;
import com.moe.myfamilybudget.domain.identity.api.auth.TokenType;

/**
 * Validation d'adresse e-mail et réinitialisation de mot de passe. L'envoi des e-mails reste à la
 * charge de l'appelant : ce service ne renvoie que le jeton brut à placer dans le lien.
 */
public class AccountRecoveryService {

    private final IdentityUserRepositoryPort users;
    private final ActionTokenService tokens;
    private final PasswordHasherPort passwordHasher;
    private final SessionService sessionService;
    private final LoginRateLimiter requestLimiter;
    private final SecurityAuditService auditService;

    public AccountRecoveryService(IdentityUserRepositoryPort users,
                                  ActionTokenService tokens,
                                  PasswordHasherPort passwordHasher,
                                  SessionService sessionService,
                                  LoginRateLimiter requestLimiter,
                                  SecurityAuditService auditService) {
        this.users = users;
        this.tokens = tokens;
        this.passwordHasher = passwordHasher;
        this.sessionService = sessionService;
        this.requestLimiter = requestLimiter;
        this.auditService = auditService;
    }

    public String issueEmailVerification(UUID userId) {
        return tokens.issueToken(userId, TokenType.EMAIL_VERIFICATION);
    }

    /** Vide si le compte est inconnu ou déjà validé : l'appelant répond de la même façon. */
    public Optional<String> requestEmailVerification(String rawEmail) {
        return limitedUser(rawEmail)
                .filter(u -> !u.emailVerified())
                .map(u -> issueEmailVerification(u.id()));
    }

    /** Vide si le compte est inconnu : l'appelant répond de la même façon. */
    public Optional<String> requestPasswordReset(String rawEmail) {
        return limitedUser(rawEmail)
                .map(u -> tokens.issueToken(u.id(), TokenType.PASSWORD_RESET));
    }

    public void verifyEmail(String rawToken) {
        ActionToken token = tokens.consumeToken(rawToken, TokenType.EMAIL_VERIFICATION);
        IdentityUser user = users.findById(token.userId()).orElseThrow(InvalidOrExpiredTokenException::new);
        users.save(new IdentityUser(user.id(), user.email(), true, user.passwordHash(),
                user.createdAt(), user.lastAuthenticatedAt(), user.role()));
        auditService.record(user.id(), SecurityEventType.EMAIL_VERIFIED, null);
    }

    public void resetPassword(String rawToken, String newPassword) {
        // Validé avant consommation : un mot de passe refusé ne brûle pas le lien.
        PasswordPolicyValidator.validate(newPassword);
        ActionToken token = tokens.consumeToken(rawToken, TokenType.PASSWORD_RESET);
        IdentityUser user = users.findById(token.userId()).orElseThrow(InvalidOrExpiredTokenException::new);
        // Le lien reçu par e-mail prouve aussi la possession de l'adresse.
        users.save(new IdentityUser(user.id(), user.email(), true, passwordHasher.hash(newPassword),
                user.createdAt(), user.lastAuthenticatedAt(), user.role()));
        sessionService.revokeAllSessions(user.id());
        auditService.record(user.id(), SecurityEventType.PASSWORD_CHANGED, "reset");
    }

    private Optional<IdentityUser> limitedUser(String rawEmail) {
        if (rawEmail == null) {
            throw new IllegalArgumentException("L'adresse e-mail est obligatoire");
        }
        EmailAddress email = new EmailAddress(rawEmail);
        requestLimiter.checkAllowed(email);
        requestLimiter.recordFailure(email);
        return users.findByEmail(email);
    }
}
