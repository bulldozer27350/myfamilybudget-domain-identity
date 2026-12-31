package com.moe.myfamilybudget.domain.identity.core.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataUserSessionRepository extends JpaRepository<UserSessionEntity, UUID> {

    Optional<UserSessionEntity> findByTokenHash(String tokenHash);

    List<UserSessionEntity> findByUserId(UUID userId);
}
