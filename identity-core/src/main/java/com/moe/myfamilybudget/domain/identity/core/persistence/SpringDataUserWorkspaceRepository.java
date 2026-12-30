package com.moe.myfamilybudget.domain.identity.core.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataUserWorkspaceRepository extends JpaRepository<UserWorkspaceEntity, UUID> {

    Optional<UserWorkspaceEntity> findByUserId(UUID userId);

    Optional<UserWorkspaceEntity> findByUserIdAndWorkspaceId(UUID userId, UUID workspaceId);

    Optional<UserWorkspaceEntity> findByWorkspaceIdAndSessionIdIsNotNull(UUID workspaceId);

    boolean existsByUserId(UUID userId);
}
