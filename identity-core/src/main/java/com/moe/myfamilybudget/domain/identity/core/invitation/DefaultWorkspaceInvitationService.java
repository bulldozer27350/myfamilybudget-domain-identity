package com.moe.myfamilybudget.domain.identity.core.invitation;

import com.moe.myfamilybudget.domain.identity.api.EmailAddress;
import com.moe.myfamilybudget.domain.identity.api.EmailAlreadyInUseException;
import com.moe.myfamilybudget.domain.identity.api.IdentityUser;
import com.moe.myfamilybudget.domain.identity.api.IdentityUserRepositoryPort;
import com.moe.myfamilybudget.domain.identity.api.UserRole;
import com.moe.myfamilybudget.domain.identity.api.UserWorkspace;
import com.moe.myfamilybudget.domain.identity.api.UserWorkspaceRepositoryPort;
import com.moe.myfamilybudget.domain.identity.api.auth.SecurityEventType;
import com.moe.myfamilybudget.domain.identity.api.invitation.InvalidInvitationException;
import com.moe.myfamilybudget.domain.identity.api.invitation.InvitationEmailMismatchException;
import com.moe.myfamilybudget.domain.identity.api.invitation.InvitationLimitExceededException;
import com.moe.myfamilybudget.domain.identity.api.invitation.InvitationPolicy;
import com.moe.myfamilybudget.domain.identity.api.invitation.InvitationStatus;
import com.moe.myfamilybudget.domain.identity.api.invitation.WorkspaceInvitation;
import com.moe.myfamilybudget.domain.identity.api.invitation.WorkspaceInvitationRepositoryPort;
import com.moe.myfamilybudget.domain.identity.api.invitation.WorkspaceInvitationService;
import com.moe.myfamilybudget.domain.identity.core.auth.OpaqueTokenService;
import com.moe.myfamilybudget.domain.identity.core.auth.SecurityAuditService;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implémentation de la création, acceptation, suivi et révocation des invitations
 * de Workspace (INV-001 à INV-003).
 */
public class DefaultWorkspaceInvitationService implements WorkspaceInvitationService {

    private final WorkspaceInvitationRepositoryPort invitationRepository;
    private final IdentityUserRepositoryPort userRepository;
    private final UserWorkspaceRepositoryPort userWorkspaceRepository;
    private final OpaqueTokenService tokenService;
    private final SecurityAuditService auditService;
    private final InvitationPolicy policy;
    private final Clock clock;

    public DefaultWorkspaceInvitationService(
            WorkspaceInvitationRepositoryPort invitationRepository,
            IdentityUserRepositoryPort userRepository,
            UserWorkspaceRepositoryPort userWorkspaceRepository,
            OpaqueTokenService tokenService,
            SecurityAuditService auditService,
            InvitationPolicy policy,
            Clock clock) {
        this.invitationRepository = Objects.requireNonNull(invitationRepository, "invitationRepository est obligatoire");
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository est obligatoire");
        this.userWorkspaceRepository = Objects.requireNonNull(userWorkspaceRepository, "userWorkspaceRepository est obligatoire");
        this.tokenService = Objects.requireNonNull(tokenService, "tokenService est obligatoire");
        this.auditService = Objects.requireNonNull(auditService, "auditService est obligatoire");
        this.policy = Objects.requireNonNull(policy, "policy est obligatoire");
        this.clock = Objects.requireNonNull(clock, "clock est obligatoire");
    }

    @Override
    @Transactional
    public CreatedInvitation createInvitation(UUID workspaceId, UUID invitedByUserId, EmailAddress targetEmail) {
        Objects.requireNonNull(workspaceId, "workspaceId est obligatoire");
        Objects.requireNonNull(invitedByUserId, "invitedByUserId est obligatoire");
        Objects.requireNonNull(targetEmail, "targetEmail est obligatoire");

        if (userRepository.existsByEmail(targetEmail)) {
            throw new EmailAlreadyInUseException(targetEmail);
        }

        Instant now = clock.instant();
        Instant windowStart = now.minus(policy.rateWindow());
        if (invitationRepository.countByWorkspaceIdAndCreatedAtAfter(workspaceId, windowStart) >= policy.maxPerWindow()) {
            throw new InvitationLimitExceededException();
        }

        // Révoque automatiquement une éventuelle invitation PENDING pour le même couple (workspaceId, email).
        invitationRepository.findPendingByWorkspaceIdAndEmail(workspaceId, targetEmail)
                .ifPresent(existing -> {
                    invitationRepository.save(withStatus(existing, InvitationStatus.REVOKED, null, now));
                    auditService.record(invitedByUserId, SecurityEventType.INVITATION_REVOKED,
                            "workspace=" + workspaceId + ",reason=replaced");
                });

        String rawToken = tokenService.generateRawToken();
        WorkspaceInvitation invitation = invitationRepository.save(new WorkspaceInvitation(
                UUID.randomUUID(),
                workspaceId,
                invitedByUserId,
                targetEmail,
                tokenService.hash(rawToken),
                InvitationStatus.PENDING,
                now.plus(policy.ttl()),
                null,
                null,
                now));

        auditService.record(invitedByUserId, SecurityEventType.INVITATION_CREATED, "workspace=" + workspaceId);
        return new CreatedInvitation(invitation, rawToken);
    }

    @Override
    @Transactional
    public AcceptedInvitation acceptInvitation(String rawToken, EmailAddress email, String passwordHash) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new InvalidInvitationException();
        }
        Objects.requireNonNull(email, "email est obligatoire");

        Instant now = clock.instant();
        WorkspaceInvitation invitation = invitationRepository.findByTokenHash(tokenService.hash(rawToken))
                .orElseThrow(InvalidInvitationException::new);

        if (invitation.status() != InvitationStatus.PENDING) {
            throw new InvalidInvitationException();
        }
        if (!now.isBefore(invitation.expiresAt())) {
            invitationRepository.save(withStatus(invitation, InvitationStatus.EXPIRED, null, null));
            throw new InvalidInvitationException();
        }
        if (!invitation.email().equals(email)) {
            throw new InvitationEmailMismatchException();
        }
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyInUseException(email);
        }

        IdentityUser user = userRepository.save(new IdentityUser(
                UUID.randomUUID(), email, false, passwordHash, now, null, UserRole.USER));
        UserWorkspace membership = userWorkspaceRepository.save(new UserWorkspace(
                UUID.randomUUID(), user.id(), invitation.workspaceId(), null, true, now, now));
        WorkspaceInvitation accepted = invitationRepository.save(
                withStatus(invitation, InvitationStatus.ACCEPTED, now, null));

        auditService.record(user.id(), SecurityEventType.INVITATION_ACCEPTED,
                "workspace=" + invitation.workspaceId());
        return new AcceptedInvitation(accepted, user, membership);
    }

    @Override
    @Transactional
    public WorkspaceInvitation revokeInvitation(UUID workspaceId, UUID revokedByUserId, UUID invitationId) {
        Objects.requireNonNull(workspaceId, "workspaceId est obligatoire");
        Objects.requireNonNull(revokedByUserId, "revokedByUserId est obligatoire");
        Objects.requireNonNull(invitationId, "invitationId est obligatoire");

        WorkspaceInvitation invitation = invitationRepository.findById(invitationId)
                .filter(inv -> inv.workspaceId().equals(workspaceId))
                .orElseThrow(InvalidInvitationException::new);

        if (invitation.status() != InvitationStatus.PENDING) {
            throw new InvalidInvitationException();
        }

        Instant now = clock.instant();
        WorkspaceInvitation revoked = invitationRepository.save(
                withStatus(invitation, InvitationStatus.REVOKED, null, now));
        auditService.record(revokedByUserId, SecurityEventType.INVITATION_REVOKED, "workspace=" + workspaceId);
        return revoked;
    }

    @Override
    public List<WorkspaceInvitation> listInvitations(UUID workspaceId) {
        Objects.requireNonNull(workspaceId, "workspaceId est obligatoire");
        Instant now = clock.instant();
        return invitationRepository.findByWorkspaceId(workspaceId).stream()
                .map(inv -> (inv.status() == InvitationStatus.PENDING && !now.isBefore(inv.expiresAt()))
                        ? withStatus(inv, InvitationStatus.EXPIRED, null, null)
                        : inv)
                .toList();
    }

    private static WorkspaceInvitation withStatus(
            WorkspaceInvitation inv, InvitationStatus status, Instant acceptedAt, Instant revokedAt) {
        return new WorkspaceInvitation(
                inv.id(),
                inv.workspaceId(),
                inv.invitedByUserId(),
                inv.email(),
                inv.tokenHash(),
                status,
                inv.expiresAt(),
                acceptedAt != null ? acceptedAt : inv.acceptedAt(),
                revokedAt != null ? revokedAt : inv.revokedAt(),
                inv.createdAt());
    }
}
