package com.moe.myfamilybudget.domain.identity.core.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataSecurityAuditEventRepository extends JpaRepository<SecurityAuditEventEntity, UUID> {

}
