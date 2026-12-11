package com.mino.pooltrainer.license

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Phase 1 implementation: validates key format locally and reports honestly that
 * no license server is connected yet. It never unlocks anything.
 */
class UnconfiguredLicenseRepository : LicenseRepository {
    private val _state = MutableStateFlow<LicenseState>(LicenseState.Unlicensed)
    override val state: StateFlow<LicenseState> = _state

    override suspend fun activate(rawKey: String): LicenseState =
        if (!LicenseKey.isWellFormed(rawKey)) LicenseState.Error(LicenseState.Reason.INVALID_KEY)
        else LicenseState.Error(LicenseState.Reason.SERVER_NOT_CONFIGURED)

    override suspend fun revalidate(): LicenseState = _state.value
}
