package com.mino.pooltrainer.license

import org.bouncycastle.crypto.params.Ed25519PublicKeyParameters
import org.bouncycastle.crypto.signers.Ed25519Signer
import org.json.JSONObject
import java.util.Base64

/**
 * Token = base64url(JSON) "." base64url(signature over the first part).
 * Only the server's public key is embedded in the app; the private key never leaves the server.
 */
class Ed25519EntitlementVerifier(publicKeyB64: String) : EntitlementVerifier {
    private val publicKey = Ed25519PublicKeyParameters(Base64.getDecoder().decode(publicKeyB64.trim()), 0)

    override fun verify(token: String, nowEpochSec: Long): Entitlement? =
        parse(token)?.takeIf { it.version == 1 && it.expiresAtEpochSec > nowEpochSec }

    private fun parse(token: String): Entitlement? {
        val parts = token.split('.')
        if (parts.size != 2) return null
        val sig = runCatching { Base64.getUrlDecoder().decode(parts[1]) }.getOrNull() ?: return null
        val body = parts[0].toByteArray(Charsets.US_ASCII)
        val signer = Ed25519Signer().apply {
            init(false, publicKey)
            update(body, 0, body.size)
        }
        if (!signer.verifySignature(sig)) return null

        return runCatching {
            val j = JSONObject(String(Base64.getUrlDecoder().decode(parts[0]), Charsets.UTF_8))
            Entitlement(
                licenseId = j.getLong("lid"),
                plan = j.getString("plan"),
                installationId = j.getString("iid"),
                issuedAtEpochSec = j.getLong("iat"),
                expiresAtEpochSec = j.getLong("exp"),
                licenseExpiresAtEpochSec = if (j.isNull("lexp")) null else j.getLong("lexp"),
                version = j.getInt("v"),
            )
        }.getOrNull()
    }
}
