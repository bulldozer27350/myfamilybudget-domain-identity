package com.moe.myfamilybudget.domain.identity.core.auth;

import com.moe.myfamilybudget.domain.identity.api.auth.MfaRecoveryCode;
import com.moe.myfamilybudget.domain.identity.api.auth.MfaRepositoryPort;
import com.moe.myfamilybudget.domain.identity.api.auth.MfaSettings;
import com.moe.myfamilybudget.domain.identity.api.auth.SecurityEventType;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Activation, vérification et récupération MFA (TOTP + 8 codes de récupération hashés ; AUTH-004).
 */
public class MfaService {

    private static final int RECOVERY_CODE_COUNT = 8;
    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final MfaRepositoryPort repository;
    private final TotpService totpService;
    private final OpaqueTokenService tokenService;
    private final SecurityAuditService auditService;
    private final Clock clock;
    private final SecureRandom secureRandom = new SecureRandom();

    public MfaService(
            MfaRepositoryPort repository,
            TotpService totpService,
            OpaqueTokenService tokenService,
            SecurityAuditService auditService,
            Clock clock) {
        this.repository = repository;
        this.totpService = totpService;
        this.tokenService = tokenService;
        this.auditService = auditService;
        this.clock = clock;
    }

    public Enrollment beginEnrollment(UUID userId, String issuer, String accountLabel) {
        String secret = totpService.generateSecretBase32();
        repository.saveSettings(new MfaSettings(userId, false, secret, null));
        String otpAuthUri = totpService.buildOtpAuthUri(issuer, accountLabel, secret);
        return new Enrollment(secret, otpAuthUri);
    }

    public List<String> confirmAndEnable(UUID userId, String verificationCode) {
        MfaSettings settings = repository.findSettingsByUserId(userId)
                .orElseThrow(() -> new IllegalStateException("Aucune configuration MFA initiée."));
        Instant now = clock.instant();
        if (!totpService.verifyCode(settings.totpSecretBase32(), verificationCode, now, 1)) {
            throw new IllegalArgumentException("Code TOTP invalide.");
        }
        repository.saveSettings(new MfaSettings(userId, true, settings.totpSecretBase32(), now));
        List<String> plainCodes = new ArrayList<>(RECOVERY_CODE_COUNT);
        List<MfaRecoveryCode> hashedCodes = new ArrayList<>(RECOVERY_CODE_COUNT);
        for (int i = 0; i < RECOVERY_CODE_COUNT; i++) {
            String rawCode = generateRecoveryCode();
            plainCodes.add(rawCode);
            hashedCodes.add(new MfaRecoveryCode(
                    UUID.randomUUID(), userId, tokenService.hash(normalize(rawCode)), null, now));
        }
        repository.replaceRecoveryCodes(userId, hashedCodes);
        auditService.record(userId, SecurityEventType.MFA_ENABLED, null);
        return plainCodes;
    }

    public boolean isEnabled(UUID userId) {
        return repository.findSettingsByUserId(userId).map(MfaSettings::enabled).orElse(false);
    }

    public boolean verifySecondFactor(UUID userId, String codeOrRecoveryCode) {
        if (codeOrRecoveryCode == null || codeOrRecoveryCode.isBlank()) {
            return false;
        }
        MfaSettings settings = repository.findSettingsByUserId(userId).orElse(null);
        if (settings == null || !settings.enabled()) {
            return true;
        }
        Instant now = clock.instant();
        if (totpService.verifyCode(settings.totpSecretBase32(), codeOrRecoveryCode.strip(), now, 1)) {
            return true;
        }
        String candidateHash = tokenService.hash(normalize(codeOrRecoveryCode));
        for (MfaRecoveryCode recoveryCode : repository.findRecoveryCodesByUserId(userId)) {
            if (!recoveryCode.isUsed() && recoveryCode.codeHash().equals(candidateHash)) {
                repository.saveRecoveryCode(new MfaRecoveryCode(
                        recoveryCode.id(), recoveryCode.userId(), recoveryCode.codeHash(), now, recoveryCode.createdAt()));
                auditService.record(userId, SecurityEventType.MFA_RECOVERY_CODE_USED, null);
                return true;
            }
        }
        return false;
    }

    public void disable(UUID userId) {
        repository.findSettingsByUserId(userId).ifPresent(settings -> {
            repository.saveSettings(new MfaSettings(userId, false, settings.totpSecretBase32(), null));
            repository.replaceRecoveryCodes(userId, List.of());
            auditService.record(userId, SecurityEventType.MFA_DISABLED, null);
        });
    }

    private String generateRecoveryCode() {
        StringBuilder sb = new StringBuilder(9);
        for (int i = 0; i < 8; i++) {
            if (i == 4) {
                sb.append('-');
            }
            sb.append(CODE_ALPHABET.charAt(secureRandom.nextInt(CODE_ALPHABET.length())));
        }
        return sb.toString();
    }

    private static String normalize(String raw) {
        return raw.strip().replace("-", "").toUpperCase();
    }

    public record Enrollment(String secretBase32, String otpAuthUri) {
    }
}
