package com.moe.myfamilybudget.domain.identity.core.auth;

import java.time.Clock;
import java.util.UUID;
import com.moe.myfamilybudget.domain.identity.api.EmailAddress;
import com.moe.myfamilybudget.domain.identity.api.IdentityUser;
import com.moe.myfamilybudget.domain.identity.api.IdentityUserRepositoryPort;
import com.moe.myfamilybudget.domain.identity.api.UserWorkspace;
import com.moe.myfamilybudget.domain.identity.api.UserWorkspaceRepositoryPort;
import com.moe.myfamilybudget.domain.identity.api.auth.AccountNotVerifiedException;
import com.moe.myfamilybudget.domain.identity.api.auth.InvalidCredentialsException;
import com.moe.myfamilybudget.domain.identity.api.auth.MfaRequiredException;
import com.moe.myfamilybudget.domain.identity.api.auth.PasswordHasherPort;
import com.moe.myfamilybudget.domain.identity.api.auth.SecurityEventType;
import com.moe.myfamilybudget.domain.identity.api.auth.TooManyLoginAttemptsException;
import com.moe.myfamilybudget.domain.identity.api.auth.WorkspaceAlreadyLockedException;
import com.moe.myfamilybudget.domain.identity.api.auth.WorkspaceSessionService;
import com.moe.myfamilybudget.domain.identity.api.lifecycle.AccountLifecycleService;

/**
 * Parcours de connexion (AUTH-001 à AUTH-005) : mot de passe, e-mail validé, second facteur,
 * ouverture de session puis réservation du Workspace.
 */
public class LoginService {

    private final IdentityUserRepositoryPort users;
    private final UserWorkspaceRepositoryPort memberships;
    private final PasswordHasherPort passwordHasher;
    private final LoginRateLimiter rateLimiter;
    private final MfaService mfaService;
    private final SessionService sessionService;
    private final WorkspaceSessionService workspaceSessionService;
    private final AccountLifecycleService lifecycleService;
    private final SecurityAuditService auditService;
    private final Clock clock;
    private final String decoyHash;

    public LoginService(IdentityUserRepositoryPort users,
                        UserWorkspaceRepositoryPort memberships,
                        PasswordHasherPort passwordHasher,
                        LoginRateLimiter rateLimiter,
                        MfaService mfaService,
                        SessionService sessionService,
                        WorkspaceSessionService workspaceSessionService,
                        AccountLifecycleService lifecycleService,
                        SecurityAuditService auditService,
                        Clock clock) {
        this.users = users;
        this.memberships = memberships;
        this.passwordHasher = passwordHasher;
        this.rateLimiter = rateLimiter;
        this.mfaService = mfaService;
        this.sessionService = sessionService;
        this.workspaceSessionService = workspaceSessionService;
        this.lifecycleService = lifecycleService;
        this.auditService = auditService;
        this.clock = clock;
        this.decoyHash = passwordHasher.hash(UUID.randomUUID().toString());
    }

    public LoginResult login(String rawEmail, String rawPassword, String mfaCode, boolean forceReplace) {
        if (rawEmail == null || rawPassword == null) {
            throw new InvalidCredentialsException();
        }
        EmailAddress email = new EmailAddress(rawEmail);
        try {
            rateLimiter.checkAllowed(email);
        } catch (TooManyLoginAttemptsException e) {
            // Compte verrouillé après trop d'échecs (brute force possible) : sans cette trace,
            // l'événement ne laissait aucune trace, ni en base ni dans les logs.
            UUID throttledUserId = users.findByEmail(email).map(IdentityUser::id).orElse(null);
            auditService.record(throttledUserId, SecurityEventType.LOGIN_THROTTLED, null);
            throw e;
        }

        IdentityUser user = users.findByEmail(email).orElse(null);
        // Vérification systématique : ne révèle pas l'existence du compte par le temps de réponse.
        String hash = user != null && user.passwordHash() != null ? user.passwordHash() : decoyHash;
        boolean passwordOk = passwordHasher.matches(rawPassword, hash);
        if (user == null || !passwordOk) {
            throw failure(email, user);
        }
        if (!user.emailVerified()) {
            throw new AccountNotVerifiedException();
        }
        boolean hasSecondFactor = mfaService.isEnabled(user.id());
        if (hasSecondFactor) {
            if (mfaCode == null || mfaCode.isBlank()) {
                throw new MfaRequiredException();
            }
            if (!mfaService.verifySecondFactor(user.id(), mfaCode)) {
                throw failure(email, user);
            }
        }
        UserWorkspace membership = memberships.findByUserId(user.id())
                .filter(UserWorkspace::enabled)
                .orElseThrow(InvalidCredentialsException::new);

        SessionService.IssuedSession issued = sessionService.createSession(user.id());
        try {
            workspaceSessionService.claimWorkspaceSession(
                    user.id(), membership.workspaceId(), issued.session().id(), forceReplace);
        } catch (WorkspaceAlreadyLockedException e) {
            sessionService.logout(issued.rawToken());
            throw e;
        }

        rateLimiter.recordSuccess(email);
        users.save(new IdentityUser(user.id(), user.email(), user.emailVerified(), user.passwordHash(),
                user.createdAt(), clock.instant(), user.role()));
        lifecycleService.resetInactivityOnLogin(user.id());
        auditService.record(user.id(), SecurityEventType.LOGIN_SUCCESS, null);
        return new LoginResult(user.id(), membership.workspaceId(), issued.rawToken());
    }

    private InvalidCredentialsException failure(EmailAddress email, IdentityUser user) {
        rateLimiter.recordFailure(email);
        auditService.record(user == null ? null : user.id(), SecurityEventType.LOGIN_FAILURE, null);
        return new InvalidCredentialsException();
    }

    public record LoginResult(UUID userId, UUID workspaceId, String rawToken) {
    }
}
