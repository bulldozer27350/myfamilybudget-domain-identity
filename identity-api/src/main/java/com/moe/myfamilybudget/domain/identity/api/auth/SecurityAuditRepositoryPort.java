package com.moe.myfamilybudget.domain.identity.api.auth;

public interface SecurityAuditRepositoryPort {

    SecurityAuditEvent save(SecurityAuditEvent event);
}
