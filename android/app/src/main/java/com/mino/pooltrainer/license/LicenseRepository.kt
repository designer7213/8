package com.mino.pooltrainer.license

import kotlinx.coroutines.flow.StateFlow

/** The server is authoritative; implementations only cache a short-lived signed entitlement. */
interface LicenseRepository {
    val state: StateFlow<LicenseState>
    suspend fun activate(rawKey: String): LicenseState
    suspend fun revalidate(): LicenseState
}

/** Payload of a server-signed (Ed25519) entitlement token. */
data class Entitlement(
    val licenseId: Long,
    val plan: String,
    val installationId: String,
    val issuedAtEpochSec: Long,
    val expiresAtEpochSec: Long,
    val licenseExpiresAtEpochSec: Long?,
    val version: Int,
)

interface EntitlementVerifier {
    /** Returns the entitlement if the signature is valid and the token has not expired, otherwise null. */
    fun verify(token: String, nowEpochSec: Long): Entitlement?
}
