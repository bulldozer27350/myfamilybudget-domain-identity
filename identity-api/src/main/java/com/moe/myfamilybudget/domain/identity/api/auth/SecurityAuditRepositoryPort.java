package com.moe.myfamilybudget.domain.identity.api.auth;

import java.util.List;

public interface SecurityAuditRepositoryPort {

    SecurityAuditEvent save(SecurityAuditEvent event);

    /**
     * Recherche paginée, du plus récent au plus ancien, filtrée selon les critères non nuls de
     * {@code criteria}. Destinée au futur endpoint /admin/security-events (observabilité).
     */
    List<SecurityAuditEvent> search(SecurityAuditSearchCriteria criteria);
}
