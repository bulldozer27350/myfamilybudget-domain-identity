package com.moe.myfamilybudget.domain.identity.core.auth;

import com.moe.myfamilybudget.domain.identity.api.auth.SecurityAuditEvent;
import com.moe.myfamilybudget.domain.identity.api.auth.SecurityAuditRepositoryPort;
import com.moe.myfamilybudget.domain.identity.api.auth.SecurityAuditSearchCriteria;
import com.moe.myfamilybudget.domain.identity.api.auth.SecurityEventType;
import java.time.Clock;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Journalisation d'audit des événements de sécurité sans secret (AUTH-005).
 *
 * <p>Chaque événement est à la fois persisté (table d'audit, consultable) et journalisé via
 * slf4j : sans cette seconde trace, aucun agrégateur de logs ni alerte basée sur les logs ne peut
 * détecter un incident de sécurité (tentative de force brute, compte verrouillé...) sans interroger
 * la base en continu. Niveau WARN pour les événements révélant un problème ou une tentative
 * suspecte, INFO pour le reste.
 */
public class SecurityAuditService {

    private static final Logger LOG = LoggerFactory.getLogger(SecurityAuditService.class);

    private static final Set<SecurityEventType> WARN_LEVEL_EVENTS = Set.of(
            SecurityEventType.LOGIN_FAILURE,
            SecurityEventType.LOGIN_THROTTLED,
            SecurityEventType.WORKSPACE_SESSION_REPLACED,
            SecurityEventType.ACCOUNT_DELETED,
            SecurityEventType.WORKSPACE_PURGED,
            SecurityEventType.INACTIVITY_DELETION_TRIGGERED,
            SecurityEventType.EMAIL_MARKED_UNREACHABLE,
            SecurityEventType.ROLE_CHANGED);

    private final SecurityAuditRepositoryPort repository;
    private final Clock clock;

    public SecurityAuditService(SecurityAuditRepositoryPort repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    public SecurityAuditEvent record(UUID userId, SecurityEventType eventType, String detail) {
        SecurityAuditEvent event = repository.save(new SecurityAuditEvent(
                UUID.randomUUID(),
                userId,
                eventType,
                clock.instant(),
                detail));
        if (WARN_LEVEL_EVENTS.contains(eventType)) {
            LOG.warn("Événement de sécurité : user={} type={} detail={}", userId, eventType, detail);
        } else {
            LOG.info("Événement de sécurité : user={} type={} detail={}", userId, eventType, detail);
        }
        return event;
    }

    /**
     * Consultation paginée de l'historique d'audit, pour le futur endpoint
     * /admin/security-events (observabilité). Ne journalise rien de plus : il ne s'agit que
     * d'une lecture.
     */
    public List<SecurityAuditEvent> search(SecurityAuditSearchCriteria criteria) {
        return repository.search(criteria);
    }
}
