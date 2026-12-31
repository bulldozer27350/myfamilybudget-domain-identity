package com.moe.myfamilybudget.domain.identity.core.persistence;

import org.springframework.transaction.annotation.Transactional;
import com.moe.myfamilybudget.domain.identity.api.UserWorkspace;
import com.moe.myfamilybudget.domain.identity.api.UserWorkspaceRepositoryPort;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaUserWorkspaceStore implements UserWorkspaceRepositoryPort {

    private final SpringDataUserWorkspaceRepository repository;

    public JpaUserWorkspaceStore(SpringDataUserWorkspaceRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public UserWorkspace save(UserWorkspace membership) {
        // Mise à jour de l'entité chargée : conserve la version du verrou optimiste.
        UserWorkspaceEntity entity = repository.findById(membership.id()).orElseGet(UserWorkspaceEntity::new);
        entity.setId(membership.id());
        entity.setUserId(membership.userId());
        entity.setWorkspaceId(membership.workspaceId());
        entity.setSessionId(membership.sessionId());
        entity.setEnabled(membership.enabled());
        entity.setCreatedAt(membership.createdAt());
        entity.setUpdatedAt(membership.updatedAt());
        // Flush immédiat : libère l'ancienne session avant d'en attribuer une autre (index unique).
        return IdentityPersistenceMapper.toDomain(repository.saveAndFlush(entity));
    }

    @Override
    public Optional<UserWorkspace> findByUserId(UUID userId) {
        return repository.findByUserId(userId).map(IdentityPersistenceMapper::toDomain);
    }

    @Override
    public Optional<UserWorkspace> findByUserIdAndWorkspaceId(UUID userId, UUID workspaceId) {
        return repository.findByUserIdAndWorkspaceId(userId, workspaceId).map(IdentityPersistenceMapper::toDomain);
    }

    @Override
    public Optional<UserWorkspace> findActiveSessionByWorkspaceId(UUID workspaceId) {
        return repository.findByWorkspaceIdAndSessionIdIsNotNull(workspaceId).map(IdentityPersistenceMapper::toDomain);
    }

    @Override
    public boolean existsByUserId(UUID userId) {
        return repository.existsByUserId(userId);
    }
}
