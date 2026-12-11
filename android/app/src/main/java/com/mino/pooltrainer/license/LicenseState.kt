package com.mino.pooltrainer.license

sealed interface LicenseState {
    data object Checking : LicenseState
    data object Unlicensed : LicenseState
    data class Active(
        val plan: String,
        val licenseExpiresAtEpochSec: Long?,   // null = lifetime
        val devicesUsed: Int,
        val maxDevices: Int,
    ) : LicenseState
    data object Expired : LicenseState
    data object Revoked : LicenseState
    data class Error(val reason: Reason) : LicenseState

    enum class Reason { NETWORK, SERVER_NOT_CONFIGURED, INVALID_KEY, DEVICE_LIMIT, SUSPENDED, RATE_LIMITED, SERVER }
}
