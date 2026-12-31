package com.moe.myfamilybudget.domain.identity.core.persistence;

import org.springframework.transaction.annotation.Transactional;
import com.moe.myfamilybudget.domain.identity.api.EmailAddress;
import com.moe.myfamilybudget.domain.identity.api.IdentityUser;
import com.moe.myfamilybudget.domain.identity.api.IdentityUserRepositoryPort;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaIdentityUserStore implements IdentityUserRepositoryPort {

    private final SpringDataIdentityUserRepository repository;

    public JpaIdentityUserStore(SpringDataIdentityUserRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public IdentityUser save(IdentityUser user) {
        // Mise à jour de l'entité chargée : conserve les colonnes de cycle de vie et RGPD.
        IdentityUserEntity entity = repository.findById(user.id()).orElseGet(IdentityUserEntity::new);
        entity.setId(user.id());
        entity.setEmail(user.email().value());
        entity.setEmailVerified(user.emailVerified());
        entity.setPasswordHash(user.passwordHash());
        entity.setCreatedAt(user.createdAt());
        entity.setLastAuthenticatedAt(user.lastAuthenticatedAt());
        return IdentityPersistenceMapper.toDomain(repository.save(entity));
    }

    @Override
    public Optional<IdentityUser> findById(UUID id) {
        return repository.findById(id).map(IdentityPersistenceMapper::toDomain);
    }

    @Override
    public Optional<IdentityUser> findByEmail(EmailAddress email) {
        return repository.findByEmail(email.value()).map(IdentityPersistenceMapper::toDomain);
    }

    @Override
    public boolean existsByEmail(EmailAddress email) {
        return repository.existsByEmail(email.value());
    }
}
