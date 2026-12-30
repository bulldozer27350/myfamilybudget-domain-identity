package com.moe.myfamilybudget.domain.identity.core.persistence;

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
    public UserWorkspace save(UserWorkspace membership) {
        return IdentityPersistenceMapper.toDomain(repository.save(IdentityPersistenceMapper.toEntity(membership)));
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
