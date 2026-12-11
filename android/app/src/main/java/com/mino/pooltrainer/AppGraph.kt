package com.mino.pooltrainer

import android.content.Context
import android.os.Build
import com.mino.pooltrainer.license.Ed25519EntitlementVerifier
import com.mino.pooltrainer.license.HttpLicenseRepository
import com.mino.pooltrainer.license.HttpLicenseTransport
import com.mino.pooltrainer.license.InstallationId
import com.mino.pooltrainer.license.LicenseRepository
import com.mino.pooltrainer.license.PrefsTokenStore
import com.mino.pooltrainer.license.UnconfiguredLicenseRepository

/** Minimal service locator; replaced by Hilt later. */
object AppGraph {
    lateinit var license: LicenseRepository
        private set

    fun init(context: Context) {
        val base = BuildConfig.LICENSE_API_BASE
        val publicKey = BuildConfig.LICENSE_PUBLIC_KEY
        license = if (base.startsWith("https://") && publicKey.isNotBlank()) {
            HttpLicenseRepository(
                transport = HttpLicenseTransport(base),
                verifier = Ed25519EntitlementVerifier(publicKey),
                store = PrefsTokenStore(context),
                installationId = InstallationId.get(context),
                deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".take(100),
            )
        } else {
            UnconfiguredLicenseRepository()
        }
    }
}
