package com.moe.myfamilybudget.domain.identity.core.persistence;

import com.moe.myfamilybudget.domain.identity.api.UserRole;
import com.moe.myfamilybudget.domain.identity.api.lifecycle.EmailDeliverabilityStatus;
import com.moe.myfamilybudget.domain.identity.api.lifecycle.InactivityReminderStage;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA d'un utilisateur MFB (ID-001).
 * Table préfixée {@code identity_} (D4, évite le mot réservé PostgreSQL {@code user}).
 */
@Entity
@Table(name = "identity_user")
public class IdentityUserEntity {

    @Id
    private UUID id;

    @Column(name = "email", nullable = false, unique = true, length = 320)
    private String email;

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified;

    @Column(name = "password_hash", length = 255)
    private String passwordHash;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "last_authenticated_at")
    private Instant lastAuthenticatedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 16)
    private UserRole role = UserRole.USER;

    @Enumerated(EnumType.STRING)
    @Column(name = "email_deliverability_status", nullable = false, length = 24)
    private EmailDeliverabilityStatus emailDeliverabilityStatus = EmailDeliverabilityStatus.DELIVERABLE;

    @Column(name = "email_unreachable_since")
    private Instant emailUnreachableSince;

    @Enumerated(EnumType.STRING)
    @Column(name = "inactivity_stage", nullable = false, length = 32)
    private InactivityReminderStage inactivityStage = InactivityReminderStage.NONE;

    @Column(name = "last_inactivity_notice_at")
    private Instant lastInactivityNoticeAt;

    public IdentityUserEntity() {
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public void setEmailVerified(boolean emailVerified) {
        this.emailVerified = emailVerified;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getLastAuthenticatedAt() {
        return lastAuthenticatedAt;
    }

    public void setLastAuthenticatedAt(Instant lastAuthenticatedAt) {
        this.lastAuthenticatedAt = lastAuthenticatedAt;
    }

    public UserRole getRole() {
        return role;
    }

    public void setRole(UserRole role) {
        this.role = role;
    }

    public EmailDeliverabilityStatus getEmailDeliverabilityStatus() {
        return emailDeliverabilityStatus;
    }

    public void setEmailDeliverabilityStatus(EmailDeliverabilityStatus emailDeliverabilityStatus) {
        this.emailDeliverabilityStatus = emailDeliverabilityStatus;
    }

    public Instant getEmailUnreachableSince() {
        return emailUnreachableSince;
    }

    public void setEmailUnreachableSince(Instant emailUnreachableSince) {
        this.emailUnreachableSince = emailUnreachableSince;
    }

    public InactivityReminderStage getInactivityStage() {
        return inactivityStage;
    }

    public void setInactivityStage(InactivityReminderStage inactivityStage) {
        this.inactivityStage = inactivityStage;
    }

    public Instant getLastInactivityNoticeAt() {
        return lastInactivityNoticeAt;
    }

    public void setLastInactivityNoticeAt(Instant lastInactivityNoticeAt) {
        this.lastInactivityNoticeAt = lastInactivityNoticeAt;
    }
}
