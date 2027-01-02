package com.moe.myfamilybudget.domain.identity.api.auth;

import java.time.Instant;
import java.util.UUID;

/**
 * Critères de recherche paginée dans l'historique d'audit de sécurité (AUTH-005), destinés au
 * futur endpoint /admin/security-events du tableau de bord d'observabilité.
 *
 * <p>Tous les filtres sont optionnels (null = non appliqué) ; la pagination est obligatoire et
 * bornée pour éviter qu'un appel mal formé ne ramène l'intégralité de la table.
 */
public record SecurityAuditSearchCriteria(
        UUID userId,
        SecurityEventType eventType,
        Instant from,
        Instant to,
        int pageNumber,
        int pageSize
) {
    private static final int MAX_PAGE_SIZE = 200;

    public SecurityAuditSearchCriteria {
        if (pageNumber < 0) {
            throw new IllegalArgumentException("pageNumber doit être >= 0");
        }
        if (pageSize <= 0 || pageSize > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("pageSize doit être compris entre 1 et " + MAX_PAGE_SIZE);
        }
    }

    /**
     * Sans aucun filtre, les événements les plus récents d'abord.
     */
    public static SecurityAuditSearchCriteria recent(int pageNumber, int pageSize) {
        return new SecurityAuditSearchCriteria(null, null, null, null, pageNumber, pageSize);
    }
}
