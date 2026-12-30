package com.moe.myfamilybudget.domain.identity.core.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataIdentityUserRepository extends JpaRepository<IdentityUserEntity, UUID> {

    Optional<IdentityUserEntity> findByEmail(String email);

    boolean existsByEmail(String email);
}
