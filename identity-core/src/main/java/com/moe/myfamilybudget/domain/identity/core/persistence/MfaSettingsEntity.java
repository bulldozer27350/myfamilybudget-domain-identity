package com.moe.myfamilybudget.domain.identity.core.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "identity_mfa_settings")
public class MfaSettingsEntity {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "enabled", nullable = false)
    private boolean enabled;

    @Column(name = "totp_secret_base32", nullable = false, length = 128)
    private String totpSecretBase32;

    @Column(name = "enabled_at")
    private Instant enabledAt;

    public MfaSettingsEntity() {}

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public String getTotpSecretBase32() { return totpSecretBase32; }
    public void setTotpSecretBase32(String totpSecretBase32) { this.totpSecretBase32 = totpSecretBase32; }
    public Instant getEnabledAt() { return enabledAt; }
    public void setEnabledAt(Instant enabledAt) { this.enabledAt = enabledAt; }
}
