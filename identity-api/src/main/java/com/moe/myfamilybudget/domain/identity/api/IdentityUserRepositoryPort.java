package com.moe.myfamilybudget.domain.identity.api;

import java.util.Optional;
import java.util.UUID;

/**
 * Port de persistance des utilisateurs du silo Identité (ID-001).
 */
public interface IdentityUserRepositoryPort {

    IdentityUser save(IdentityUser user);

    Optional<IdentityUser> findById(UUID id);

    Optional<IdentityUser> findByEmail(EmailAddress email);

    boolean existsByEmail(EmailAddress email);
}
