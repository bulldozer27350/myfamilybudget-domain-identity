package com.moe.myfamilybudget.domain.identity.core.persistence;

import com.moe.myfamilybudget.domain.identity.api.auth.SecurityEventType;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataSecurityAuditEventRepository extends JpaRepository<SecurityAuditEventEntity, UUID> {

    // Chaque filtre est optionnel (NULL = non applique) : une seule requete couvre toutes les
    // combinaisons possibles plutot que de multiplier les methodes derivees par Spring Data.
    @Query("""
            SELECT e FROM SecurityAuditEventEntity e
            WHERE (:userId IS NULL OR e.userId = :userId)
              AND (:eventType IS NULL OR e.eventType = :eventType)
              AND (:from IS NULL OR e.occurredAt >= :from)
              AND (:to IS NULL OR e.occurredAt <= :to)
            ORDER BY e.occurredAt DESC
            """)
    Page<SecurityAuditEventEntity> search(
            @Param("userId") UUID userId,
            @Param("eventType") SecurityEventType eventType,
            @Param("from") Instant from,
            @Param("to") Instant to,
            Pageable pageable);
}
