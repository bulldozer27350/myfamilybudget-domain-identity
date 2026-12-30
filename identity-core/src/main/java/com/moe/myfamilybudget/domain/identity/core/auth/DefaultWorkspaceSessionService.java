package com.moe.myfamilybudget.domain.identity.core.auth;

import com.moe.myfamilybudget.domain.identity.api.UserWorkspace;
import com.moe.myfamilybudget.domain.identity.api.UserWorkspaceRepositoryPort;
import com.moe.myfamilybudget.domain.identity.api.auth.AuthPolicy;
import com.moe.myfamilybudget.domain.identity.api.auth.SecurityEventType;
import com.moe.myfamilybudget.domain.identity.api.auth.UserSession;
import com.moe.myfamilybudget.domain.identity.api.auth.UserSessionRepositoryPort;
import com.moe.myfamilybudget.domain.identity.api.auth.WorkspaceAlreadyLockedException;
import com.moe.myfamilybudget.domain.identity.api.auth.WorkspaceSessionService;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implémentation de l'exclusivité de session par Workspace (SESS-001).
 *
 * <p>Applique :
 * <ul>
 *     <li>la libération paresseuse des sessions expirées ou révoquées lors de l'acquisition ;</li>
 *     <li>le refus explicite ({@link WorkspaceAlreadyLockedException}) sans confirmation ;</li>
 *     <li>la révocation atomique de l'ancienne session et son audit lors d'une reprise confirmée.</li>
 * </ul>
 * </p>
 */
public class DefaultWorkspaceSessionService implements WorkspaceSessionService {

    private final UserWorkspaceRepositoryPort userWorkspaceRepository;
    private final UserSessionRepositoryPort sessionRepository;
    private final SecurityAuditService auditService;
    private final AuthPolicy policy;
    private final Clock clock;

    public DefaultWorkspaceSessionService(
            UserWorkspaceRepositoryPort userWorkspaceRepository,
            UserSessionRepositoryPort sessionRepository,
            SecurityAuditService auditService,
            AuthPolicy policy,
            Clock clock) {
        this.userWorkspaceRepository = Objects.requireNonNull(userWorkspaceRepository, "userWorkspaceRepository est obligatoire");
        this.sessionRepository = Objects.requireNonNull(sessionRepository, "sessionRepository est obligatoire");
        this.auditService = Objects.requireNonNull(auditService, "auditService est obligatoire");
        this.policy = Objects.requireNonNull(policy, "policy est obligatoire");
        this.clock = Objects.requireNonNull(clock, "clock est obligatoire");
    }

    @Override
    @Transactional
    public WorkspaceSessionClaim claimWorkspaceSession(
            UUID userId, UUID workspaceId, UUID sessionId, boolean forceReplace) {
        Objects.requireNonNull(userId, "userId est obligatoire");
        Objects.requireNonNull(workspaceId, "workspaceId est obligatoire");
        Objects.requireNonNull(sessionId, "sessionId est obligatoire");

        Instant now = clock.instant();
        UserWorkspace requesterMembership = userWorkspaceRepository
                .findByUserIdAndWorkspaceId(userId, workspaceId)
                .filter(UserWorkspace::enabled)
                .orElseThrow(() -> new IllegalStateException("L'utilisateur n'est pas membre actif de ce Workspace."));

        UserSession requestedSession = sessionRepository.findById(sessionId)
                .filter(s -> s.userId().equals(userId))
                .filter(s -> isSessionActive(s, now))
                .orElseThrow(() -> new IllegalStateException("La session demandée est invalide, révoquée ou expirée."));

        boolean replacedPrevious = false;
        UUID previousUserId = null;
        UUID previousSessionId = null;

        Optional<UserWorkspace> currentHolderOpt = userWorkspaceRepository.findActiveSessionByWorkspaceId(workspaceId);
        if (currentHolderOpt.isPresent()) {
            UserWorkspace currentHolder = currentHolderOpt.get();
            UUID holderSessionId = currentHolder.sessionId();

            // Déjà détenteur avec la même session : idempotent.
            if (currentHolder.userId().equals(userId) && sessionId.equals(holderSessionId)) {
                return new WorkspaceSessionClaim(workspaceId, sessionId, false, null, null);
            }

            UserSession holderSession = sessionRepository.findById(holderSessionId).orElse(null);
            if (holderSession == null || !isSessionActive(holderSession, now)) {
                // Libération paresseuse : l'ancienne session n'est plus valide.
                clearSession(currentHolder, now);
                if (currentHolder.id().equals(requesterMembership.id())) {
                    requesterMembership = withSession(currentHolder, null, now);
                }
            } else if (!forceReplace) {
                throw new WorkspaceAlreadyLockedException(
                        workspaceId, holderSession.id(), holderSession.lastActivityAt());
            } else {
                // Reprise explicitement confirmée par l'utilisateur.
                replacedPrevious = true;
                previousUserId = currentHolder.userId();
                previousSessionId = holderSession.id();

                clearSession(currentHolder, now);
                if (currentHolder.id().equals(requesterMembership.id())) {
                    requesterMembership = withSession(currentHolder, null, now);
                }
                sessionRepository.save(new UserSession(
                        holderSession.id(),
                        holderSession.userId(),
                        holderSession.tokenHash(),
                        holderSession.createdAt(),
                        holderSession.lastActivityAt(),
                        holderSession.expiresAt(),
                        now));
                auditService.record(previousUserId, SecurityEventType.WORKSPACE_SESSION_REPLACED,
                        "workspace=" + workspaceId);
            }
        }

        userWorkspaceRepository.save(withSession(requesterMembership, requestedSession.id(), now));
        auditService.record(userId, SecurityEventType.WORKSPACE_SESSION_CLAIMED, "workspace=" + workspaceId);

        return new WorkspaceSessionClaim(
                workspaceId, requestedSession.id(), replacedPrevious, previousUserId, previousSessionId);
    }

    @Override
    @Transactional
    public void releaseSession(UUID userId, UUID workspaceId, UUID sessionId) {
        Objects.requireNonNull(userId, "userId est obligatoire");
        Objects.requireNonNull(workspaceId, "workspaceId est obligatoire");
        Objects.requireNonNull(sessionId, "sessionId est obligatoire");

        Instant now = clock.instant();
        userWorkspaceRepository.findByUserIdAndWorkspaceId(userId, workspaceId)
                .filter(m -> sessionId.equals(m.sessionId()))
                .ifPresent(membership -> {
                    clearSession(membership, now);
                    auditService.record(userId, SecurityEventType.WORKSPACE_SESSION_RELEASED,
                            "workspace=" + workspaceId);
                });
    }

    @Override
    @Transactional
    public boolean releaseExpiredSession(UUID workspaceId) {
        Objects.requireNonNull(workspaceId, "workspaceId est obligatoire");
        Instant now = clock.instant();

        Optional<UserWorkspace> holderOpt = userWorkspaceRepository.findActiveSessionByWorkspaceId(workspaceId);
        if (holderOpt.isEmpty()) {
            return false;
        }
        UserWorkspace holder = holderOpt.get();
        UserSession holderSession = sessionRepository.findById(holder.sessionId()).orElse(null);
        if (holderSession == null || !isSessionActive(holderSession, now)) {
            clearSession(holder, now);
            auditService.record(holder.userId(), SecurityEventType.WORKSPACE_SESSION_RELEASED,
                    "workspace=" + workspaceId + ",reason=expired");
            return true;
        }
        return false;
    }

    private boolean isSessionActive(UserSession session, Instant now) {
        boolean idleExpired = !now.isBefore(session.lastActivityAt().plus(policy.idleSessionTimeout()));
        boolean absoluteExpired = !now.isBefore(session.expiresAt());
        return !session.isRevoked() && !idleExpired && !absoluteExpired;
    }

    private void clearSession(UserWorkspace membership, Instant now) {
        userWorkspaceRepository.save(withSession(membership, null, now));
    }

    private static UserWorkspace withSession(UserWorkspace membership, UUID sessionId, Instant now) {
        return new UserWorkspace(
                membership.id(),
                membership.userId(),
                membership.workspaceId(),
                sessionId,
                membership.enabled(),
                membership.createdAt(),
                now);
    }
}
