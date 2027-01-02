package com.moe.myfamilybudget.domain.identity.core.service;

import com.moe.myfamilybudget.domain.identity.api.EmailAddress;
import com.moe.myfamilybudget.domain.identity.api.EmailAlreadyInUseException;
import com.moe.myfamilybudget.domain.identity.api.IdentityRegistrationService;
import com.moe.myfamilybudget.domain.identity.api.IdentityUser;
import com.moe.myfamilybudget.domain.identity.api.IdentityUserRepositoryPort;
import com.moe.myfamilybudget.domain.identity.api.UserAlreadyAssignedToWorkspaceException;
import com.moe.myfamilybudget.domain.identity.api.UserRole;
import com.moe.myfamilybudget.domain.identity.api.UserWorkspace;
import com.moe.myfamilybudget.domain.identity.api.UserWorkspaceRepositoryPort;
import com.moe.myfamilybudget.domain.identity.api.Workspace;
import com.moe.myfamilybudget.domain.identity.api.WorkspaceRepositoryPort;
import com.moe.myfamilybudget.domain.identity.api.WorkspaceStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implémentation transactionnelle de la création atomique compte + Workspace (ID-004)
 * et de la règle « un compte, un Workspace » (ID-005).
 */
@Service
public class DefaultIdentityRegistrationService implements IdentityRegistrationService {

    private final IdentityUserRepositoryPort userRepository;
    private final WorkspaceRepositoryPort workspaceRepository;
    private final UserWorkspaceRepositoryPort userWorkspaceRepository;
    private final Clock clock;

    @Autowired
    public DefaultIdentityRegistrationService(
            IdentityUserRepositoryPort userRepository,
            WorkspaceRepositoryPort workspaceRepository,
            UserWorkspaceRepositoryPort userWorkspaceRepository) {
        this(userRepository, workspaceRepository, userWorkspaceRepository, Clock.systemUTC());
    }

    public DefaultIdentityRegistrationService(
            IdentityUserRepositoryPort userRepository,
            WorkspaceRepositoryPort workspaceRepository,
            UserWorkspaceRepositoryPort userWorkspaceRepository,
            Clock clock) {
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository est obligatoire");
        this.workspaceRepository = Objects.requireNonNull(workspaceRepository, "workspaceRepository est obligatoire");
        this.userWorkspaceRepository = Objects.requireNonNull(userWorkspaceRepository, "userWorkspaceRepository est obligatoire");
        this.clock = Objects.requireNonNull(clock, "clock est obligatoire");
    }

    @Override
    @Transactional
    public RegistrationResult registerWithNewWorkspace(
            EmailAddress email, String passwordHash, String workspaceName) {
        Objects.requireNonNull(email, "email est obligatoire");
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyInUseException(email);
        }

        Instant now = clock.instant();
        IdentityUser user = userRepository.save(new IdentityUser(
                UUID.randomUUID(),
                email,
                false,
                passwordHash,
                now,
                null,
                UserRole.USER));

        Workspace workspace = workspaceRepository.save(new Workspace(
                UUID.randomUUID(),
                workspaceName,
                WorkspaceStatus.ACTIVE,
                now,
                now));

        UserWorkspace membership = userWorkspaceRepository.save(new UserWorkspace(
                UUID.randomUUID(),
                user.id(),
                workspace.id(),
                null,
                true,
                now,
                now));

        return new RegistrationResult(user, workspace, membership);
    }

    @Override
    @Transactional
    public UserWorkspace assignUserToWorkspace(UUID userId, UUID workspaceId) {
        Objects.requireNonNull(userId, "userId est obligatoire");
        Objects.requireNonNull(workspaceId, "workspaceId est obligatoire");
        if (userWorkspaceRepository.existsByUserId(userId)) {
            throw new UserAlreadyAssignedToWorkspaceException(userId);
        }

        Instant now = clock.instant();
        return userWorkspaceRepository.save(new UserWorkspace(
                UUID.randomUUID(),
                userId,
                workspaceId,
                null,
                true,
                now,
                now));
    }
}
