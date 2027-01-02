package com.moe.myfamilybudget.domain.identity.core.persistence;

import com.moe.myfamilybudget.domain.identity.api.EmailAddress;
import com.moe.myfamilybudget.domain.identity.api.IdentityUser;
import com.moe.myfamilybudget.domain.identity.api.UserWorkspace;
import com.moe.myfamilybudget.domain.identity.api.Workspace;

/**
 * Conversions bidirectionnelles entre les entités JPA et les modèles purs de {@code identity-api}.
 */
public final class IdentityPersistenceMapper {

    private IdentityPersistenceMapper() {
    }

    public static IdentityUser toDomain(IdentityUserEntity entity) {
        return new IdentityUser(
                entity.getId(),
                new EmailAddress(entity.getEmail()),
                entity.isEmailVerified(),
                entity.getPasswordHash(),
                entity.getCreatedAt(),
                entity.getLastAuthenticatedAt(),
                entity.getRole());
    }

    public static IdentityUserEntity toEntity(IdentityUser domain) {
        IdentityUserEntity entity = new IdentityUserEntity();
        entity.setId(domain.id());
        entity.setEmail(domain.email().value());
        entity.setEmailVerified(domain.emailVerified());
        entity.setPasswordHash(domain.passwordHash());
        entity.setCreatedAt(domain.createdAt());
        entity.setLastAuthenticatedAt(domain.lastAuthenticatedAt());
        entity.setRole(domain.role());
        return entity;
    }

    public static Workspace toDomain(WorkspaceEntity entity) {
        return new Workspace(
                entity.getId(),
                entity.getName(),
                entity.getStatus(),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }

    public static WorkspaceEntity toEntity(Workspace domain) {
        WorkspaceEntity entity = new WorkspaceEntity();
        entity.setId(domain.id());
        entity.setName(domain.name());
        entity.setStatus(domain.status());
        entity.setCreatedAt(domain.createdAt());
        entity.setUpdatedAt(domain.updatedAt());
        return entity;
    }

    public static UserWorkspace toDomain(UserWorkspaceEntity entity) {
        return new UserWorkspace(
                entity.getId(),
                entity.getUserId(),
                entity.getWorkspaceId(),
                entity.getSessionId(),
                entity.isEnabled(),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }

    public static UserWorkspaceEntity toEntity(UserWorkspace domain) {
        UserWorkspaceEntity entity = new UserWorkspaceEntity();
        entity.setId(domain.id());
        entity.setUserId(domain.userId());
        entity.setWorkspaceId(domain.workspaceId());
        entity.setSessionId(domain.sessionId());
        entity.setEnabled(domain.enabled());
        entity.setCreatedAt(domain.createdAt());
        entity.setUpdatedAt(domain.updatedAt());
        return entity;
    }
}
