package com.moe.myfamilybudget.domain.identity.core.persistence;

import java.util.List;
import java.util.Optional;
import com.moe.myfamilybudget.domain.identity.api.auth.TokenType;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataActionTokenRepository extends JpaRepository<ActionTokenEntity, UUID> {

    Optional<ActionTokenEntity> findByTokenHashAndType(String tokenHash, TokenType type);

    List<ActionTokenEntity> findByUserIdAndType(UUID userId, TokenType type);

    List<ActionTokenEntity> findByUserId(UUID userId);
}
