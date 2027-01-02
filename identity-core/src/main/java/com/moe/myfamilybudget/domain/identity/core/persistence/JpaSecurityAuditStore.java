package com.moe.myfamilybudget.domain.identity.core.persistence;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import com.moe.myfamilybudget.domain.identity.api.auth.SecurityAuditEvent;
import com.moe.myfamilybudget.domain.identity.api.auth.SecurityAuditRepositoryPort;
import com.moe.myfamilybudget.domain.identity.api.auth.SecurityAuditSearchCriteria;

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

    @Override
    @Transactional(readOnly = true)
    public List<SecurityAuditEvent> search(SecurityAuditSearchCriteria criteria) {
        Page<SecurityAuditEventEntity> page = repository.search(
                criteria.userId(),
                criteria.eventType(),
                criteria.from(),
                criteria.to(),
                PageRequest.of(criteria.pageNumber(), criteria.pageSize()));
        return page.map(this::toDomain).getContent();
    }

    private SecurityAuditEvent toDomain(SecurityAuditEventEntity entity) {
        return new SecurityAuditEvent(
                entity.getId(),
                entity.getUserId(),
                entity.getEventType(),
                entity.getOccurredAt(),
                entity.getDetail());
    }
}
