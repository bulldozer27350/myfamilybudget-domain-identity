package com.moe.myfamilybudget.domain.identity.core.persistence;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import java.util.List;
import java.util.Optional;
import com.moe.myfamilybudget.domain.identity.api.auth.MfaRecoveryCode;
import com.moe.myfamilybudget.domain.identity.api.auth.MfaRepositoryPort;
import com.moe.myfamilybudget.domain.identity.api.auth.MfaSettings;

@Repository
public class JpaMfaStore implements MfaRepositoryPort {

    private final SpringDataMfaSettingsRepository settingsRepository;
    private final SpringDataMfaRecoveryCodeRepository codeRepository;

    public JpaMfaStore(SpringDataMfaSettingsRepository settingsRepository,
                       SpringDataMfaRecoveryCodeRepository codeRepository) {
        this.settingsRepository = settingsRepository;
        this.codeRepository = codeRepository;
    }

    @Override
    @Transactional
    public MfaSettings saveSettings(MfaSettings settings) {
        MfaSettingsEntity entity = new MfaSettingsEntity();
        entity.setUserId(settings.userId());
        entity.setEnabled(settings.enabled());
        entity.setTotpSecretBase32(settings.totpSecretBase32());
        entity.setEnabledAt(settings.enabledAt());
        settingsRepository.save(entity);
        return settings;
    }

    @Override
    public Optional<MfaSettings> findSettingsByUserId(UUID userId) {
        return settingsRepository.findById(userId)
                .map(e -> new MfaSettings(e.getUserId(), e.isEnabled(), e.getTotpSecretBase32(), e.getEnabledAt()));
    }

    @Override
    @Transactional
    public void replaceRecoveryCodes(UUID userId, List<MfaRecoveryCode> codes) {
        codeRepository.deleteAll(codeRepository.findByUserId(userId));
        codes.forEach(this::saveRecoveryCode);
    }

    @Override
    public List<MfaRecoveryCode> findRecoveryCodesByUserId(UUID userId) {
        return codeRepository.findByUserId(userId).stream()
                .map(e -> new MfaRecoveryCode(e.getId(), e.getUserId(), e.getCodeHash(),
                        e.getUsedAt(), e.getCreatedAt()))
                .toList();
    }

    @Override
    @Transactional
    public MfaRecoveryCode saveRecoveryCode(MfaRecoveryCode code) {
        MfaRecoveryCodeEntity entity = new MfaRecoveryCodeEntity();
        entity.setId(code.id());
        entity.setUserId(code.userId());
        entity.setCodeHash(code.codeHash());
        entity.setUsedAt(code.usedAt());
        entity.setCreatedAt(code.createdAt());
        codeRepository.save(entity);
        return code;
    }
}
