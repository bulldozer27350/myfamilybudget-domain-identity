package com.moe.myfamilybudget.domain.identity.api.auth;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MfaRepositoryPort {

    MfaSettings saveSettings(MfaSettings settings);

    Optional<MfaSettings> findSettingsByUserId(UUID userId);

    void replaceRecoveryCodes(UUID userId, List<MfaRecoveryCode> codes);

    List<MfaRecoveryCode> findRecoveryCodesByUserId(UUID userId);

    MfaRecoveryCode saveRecoveryCode(MfaRecoveryCode code);
}
