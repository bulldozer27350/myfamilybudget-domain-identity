package com.moe.myfamilybudget.domain.identity.core.persistence;

import com.moe.myfamilybudget.domain.identity.api.Workspace;
import com.moe.myfamilybudget.domain.identity.api.WorkspaceRepositoryPort;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaWorkspaceStore implements WorkspaceRepositoryPort {

    private final SpringDataWorkspaceRepository repository;

    public JpaWorkspaceStore(SpringDataWorkspaceRepository repository) {
        this.repository = repository;
    }

    @Override
    public Workspace save(Workspace workspace) {
        return IdentityPersistenceMapper.toDomain(repository.save(IdentityPersistenceMapper.toEntity(workspace)));
    }

    @Override
    public Optional<Workspace> findById(UUID id) {
        return repository.findById(id).map(IdentityPersistenceMapper::toDomain);
    }
}
