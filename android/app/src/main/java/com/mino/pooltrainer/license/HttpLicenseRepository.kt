package com.mino.pooltrainer.license

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

/**
 * Activation and revalidation against the license server.
 * Offline, the app stays unlocked only while the last signed token is unexpired (default 24h);
 * after that it needs the server again. A one-time activation never unlocks permanently.
 */
class HttpLicenseRepository(
    private val transport: LicenseTransport,
    private val verifier: EntitlementVerifier,
    private val store: TokenStore,
    private val installationId: String,
    private val deviceName: String,
    private val clock: () -> Long = { System.currentTimeMillis() / 1000 },
) : LicenseRepository {

    private val _state = MutableStateFlow(fromToken(store.token) ?: LicenseState.Unlicensed)
    override val state: StateFlow<LicenseState> = _state.asStateFlow()

    override suspend fun activate(rawKey: String): LicenseState {
        if (!LicenseKey.isWellFormed(rawKey)) return LicenseState.Error(LicenseState.Reason.INVALID_KEY)
        val body = JSONObject()
            .put("license_key", LicenseKey.normalize(rawKey))
            .put("installation_id", installationId)
            .put("device_name", deviceName)
        val result = handle(transport.post("/license/activate", body), fromValidate = false)
        if (result is LicenseState.Active) _state.value = result
        return result
    }

    override suspend fun revalidate(): LicenseState {
        val token = store.token ?: return LicenseState.Unlicensed.also { _state.value = it }
        val body = JSONObject().put("token", token).put("installation_id", installationId)
        val result = handle(transport.post("/license/validate", body), fromValidate = true)
        _state.value = if (result is LicenseState.Error && result.reason == LicenseState.Reason.NETWORK) {
            fromToken(token) ?: result
        } else {
            result
        }
        return _state.value
    }

    private fun handle(r: ApiResult, fromValidate: Boolean): LicenseState = when (r) {
        ApiResult.Network -> LicenseState.Error(LicenseState.Reason.NETWORK)
        is ApiResult.Ok -> {
            val token = r.data.optString("token")
            val state = fromToken(token)
            if (state != null) {
                store.save(token, r.data.optInt("devices_used"), r.data.optInt("device_limit"))
                fromToken(token)!!
            } else {
                LicenseState.Error(LicenseState.Reason.SERVER)
            }
        }
        is ApiResult.Fail -> {
            val state = when (r.code) {
                "LICENSE_EXPIRED" -> LicenseState.Expired
                "LICENSE_REVOKED", "DEVICE_REVOKED", "INVALID_TOKEN" -> LicenseState.Revoked
                "LICENSE_SUSPENDED" -> LicenseState.Error(LicenseState.Reason.SUSPENDED)
                "INVALID_KEY" -> LicenseState.Error(LicenseState.Reason.INVALID_KEY)
                "DEVICE_LIMIT" -> LicenseState.Error(LicenseState.Reason.DEVICE_LIMIT)
                "RATE_LIMITED" -> LicenseState.Error(LicenseState.Reason.RATE_LIMITED)
                else -> LicenseState.Error(LicenseState.Reason.SERVER)
            }
            // The server's verdict on the stored license removes the cached entitlement.
            if (fromValidate && r.code != "RATE_LIMITED" && !r.code.startsWith("SERVER")) store.clear()
            state
        }
    }

    private fun fromToken(token: String?): LicenseState.Active? {
        val e = token?.let { verifier.verify(it, clock()) } ?: return null
        if (e.installationId != installationId) return null
        return LicenseState.Active(e.plan, e.licenseExpiresAtEpochSec, store.devicesUsed, store.deviceLimit)
    }
}
