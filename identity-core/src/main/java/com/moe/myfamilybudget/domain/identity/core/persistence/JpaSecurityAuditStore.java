package com.moe.myfamilybudget.domain.identity.core.persistence;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import com.moe.myfamilybudget.domain.identity.api.auth.SecurityAuditEvent;
import com.moe.myfamilybudget.domain.identity.api.auth.SecurityAuditRepositoryPort;

@Repository
public class JpaSecurityAuditStore implements SecurityAuditRepositoryPort {

    private static final int DETAIL_MAX_LENGTH = 255;

    private final SpringDataSecurityAuditEventRepository repository;

    public JpaSecurityAuditStore(SpringDataSecurityAuditEventRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public SecurityAuditEvent save(SecurityAuditEvent event) {
        SecurityAuditEventEntity entity = new SecurityAuditEventEntity();
        entity.setId(event.id());
        entity.setUserId(event.userId());
        entity.setEventType(event.eventType());
        entity.setOccurredAt(event.occurredAt());
        String detail = event.detail();
        entity.setDetail(detail != null && detail.length() > DETAIL_MAX_LENGTH
                ? detail.substring(0, DETAIL_MAX_LENGTH)
                : detail);
        repository.save(entity);
        return event;
    }
}
