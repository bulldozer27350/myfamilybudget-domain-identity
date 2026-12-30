package com.moe.myfamilybudget.domain.identity.core.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA d'association utilisateur / Workspace / session active (ID-003, ID-005).
 *
 * <p>Contraintes garanties au niveau schéma :
 * <ul>
 *     <li>unicité {@code (user_id, workspace_id)} ;</li>
 *     <li>unicité {@code (user_id)} (« un compte, un Workspace ») ;</li>
 *     <li>unicité partielle de {@code workspace_id} lorsque {@code session_id IS NOT NULL}
 *     (portée par le changelog Liquibase PostgreSQL).</li>
 * </ul>
 * </p>
 */
@Entity
@Table(
        name = "identity_user_workspace",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_identity_user_workspace_pair", columnNames = {"user_id", "workspace_id"}),
                @UniqueConstraint(name = "uq_identity_user_workspace_user", columnNames = {"user_id"})
        }
)
public class UserWorkspaceEntity {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "workspace_id", nullable = false)
    private UUID workspaceId;

    @Column(name = "session_id")
    private UUID sessionId;

    @Column(name = "enabled", nullable = false)
    private boolean enabled;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    public UserWorkspaceEntity() {
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public UUID getWorkspaceId() {
        return workspaceId;
    }

    public void setWorkspaceId(UUID workspaceId) {
        this.workspaceId = workspaceId;
    }

    public UUID getSessionId() {
        return sessionId;
    }

    public void setSessionId(UUID sessionId) {
        this.sessionId = sessionId;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public long getVersion() {
        return version;
    }

    public void setVersion(long version) {
        this.version = version;
    }
}
