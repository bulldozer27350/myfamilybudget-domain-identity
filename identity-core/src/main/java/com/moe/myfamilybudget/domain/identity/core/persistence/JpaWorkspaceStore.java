package com.moe.myfamilybudget.domain.identity.core.persistence;

import org.springframework.transaction.annotation.Transactional;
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
    @Transactional
    public Workspace save(Workspace workspace) {
        WorkspaceEntity entity = repository.findById(workspace.id()).orElseGet(WorkspaceEntity::new);
        entity.setId(workspace.id());
        entity.setName(workspace.name());
        entity.setStatus(workspace.status());
        entity.setCreatedAt(workspace.createdAt());
        entity.setUpdatedAt(workspace.updatedAt());
        return IdentityPersistenceMapper.toDomain(repository.save(entity));
    }

    @Override
    public Optional<Workspace> findById(UUID id) {
        return repository.findById(id).map(IdentityPersistenceMapper::toDomain);
    }
}
