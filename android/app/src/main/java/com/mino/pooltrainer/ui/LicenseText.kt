package com.mino.pooltrainer.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.mino.pooltrainer.R
import com.mino.pooltrainer.license.LicenseState

@Composable
fun licenseText(s: LicenseState): String = when (s) {
    LicenseState.Checking -> stringResource(R.string.lic_checking)
    LicenseState.Unlicensed -> stringResource(R.string.lic_none)
    is LicenseState.Active -> {
        val exp = s.licenseExpiresAtEpochSec
        val period = if (exp == null) stringResource(R.string.lic_lifetime)
        else stringResource(R.string.lic_days_left, ((exp - System.currentTimeMillis() / 1000) / 86400).coerceAtLeast(0).toInt())
        stringResource(R.string.lic_active, "${s.plan} · $period")
    }
    LicenseState.Expired -> stringResource(R.string.lic_expired)
    LicenseState.Revoked -> stringResource(R.string.lic_revoked)
    is LicenseState.Error -> stringResource(
        when (s.reason) {
            LicenseState.Reason.NETWORK -> R.string.err_network
            LicenseState.Reason.SERVER_NOT_CONFIGURED -> R.string.err_server_not_configured
            LicenseState.Reason.INVALID_KEY -> R.string.err_invalid_key
            LicenseState.Reason.DEVICE_LIMIT -> R.string.err_device_limit
            LicenseState.Reason.SUSPENDED -> R.string.err_suspended
            LicenseState.Reason.RATE_LIMITED -> R.string.err_rate_limited
            LicenseState.Reason.SERVER -> R.string.err_server
        }
    )
}
