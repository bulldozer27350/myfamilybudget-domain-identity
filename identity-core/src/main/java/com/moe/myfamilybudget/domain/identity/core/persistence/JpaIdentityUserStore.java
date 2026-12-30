package com.moe.myfamilybudget.domain.identity.core.persistence;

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
    public IdentityUser save(IdentityUser user) {
        return IdentityPersistenceMapper.toDomain(repository.save(IdentityPersistenceMapper.toEntity(user)));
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
