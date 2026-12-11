package com.mino.pooltrainer.license

import kotlinx.coroutines.runBlocking
import org.bouncycastle.crypto.generators.Ed25519KeyPairGenerator
import org.bouncycastle.crypto.params.Ed25519KeyGenerationParameters
import org.bouncycastle.crypto.params.Ed25519PrivateKeyParameters
import org.bouncycastle.crypto.params.Ed25519PublicKeyParameters
import org.bouncycastle.crypto.signers.Ed25519Signer
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.SecureRandom
import java.util.Base64

private const val IID = "aaaaaaaa-1111-4111-8111-111111111111"
private const val NOW = 10_000L

class HttpLicenseRepositoryTest {
    private val keys = Ed25519KeyPairGenerator().apply { init(Ed25519KeyGenerationParameters(SecureRandom())) }.generateKeyPair()
    private val priv = keys.private as Ed25519PrivateKeyParameters
    private val pubB64 = Base64.getEncoder().encodeToString((keys.public as Ed25519PublicKeyParameters).encoded)
    private val verifier = Ed25519EntitlementVerifier(pubB64)
    private val b64u = Base64.getUrlEncoder().withoutPadding()

    private fun token(exp: Long = NOW + 3600, iid: String = IID, plan: String = "monthly"): String {
        val body = b64u.encodeToString("""{"v":1,"lid":7,"plan":"$plan","iid":"$iid","iat":$NOW,"exp":$exp,"lexp":null}""".toByteArray())
        val sig = Ed25519Signer().apply { init(true, priv); val b = body.toByteArray(); update(b, 0, b.size) }.generateSignature()
        return body + "." + b64u.encodeToString(sig)
    }

    private class MemStore : TokenStore {
        override var token: String? = null
        override var devicesUsed = 0
        override var deviceLimit = 0
        override fun save(token: String, devicesUsed: Int, deviceLimit: Int) { this.token = token; this.devicesUsed = devicesUsed; this.deviceLimit = deviceLimit }
        override fun clear() { token = null }
    }

    private fun repo(store: TokenStore, transport: LicenseTransport) =
        HttpLicenseRepository(transport, verifier, store, IID, "Test", clock = { NOW })

    private fun transport(r: ApiResult) = object : LicenseTransport {
        override suspend fun post(path: String, body: JSONObject): ApiResult = r
    }

    private fun ok(t: String) = ApiResult.Ok(JSONObject().put("token", t).put("devices_used", 1).put("device_limit", 2))

    // --- verifier ---
    @Test fun validTokenVerifies() = assertNotNull(verifier.verify(token(), NOW))

    @Test fun expiredTokenRejected() = assertNull(verifier.verify(token(exp = NOW - 1), NOW))

    @Test fun tamperedTokenRejected() {
        val t = token()
        val forged = b64u.encodeToString(String(Base64.getUrlDecoder().decode(t.substringBefore('.'))).replace("monthly", "lifetime").toByteArray())
        assertNull(verifier.verify(forged + "." + t.substringAfter('.'), NOW))
    }

    @Test fun otherKeyRejected() {
        val other = Ed25519KeyPairGenerator().apply { init(Ed25519KeyGenerationParameters(SecureRandom())) }.generateKeyPair()
        val otherB64 = Base64.getEncoder().encodeToString((other.public as Ed25519PublicKeyParameters).encoded)
        assertNull(Ed25519EntitlementVerifier(otherB64).verify(token(), NOW))
    }

    // --- repository ---
    @Test fun activationStoresTokenAndUnlocks() = runBlocking {
        val store = MemStore()
        val s = repo(store, transport(ok(token()))).activate("MINO-AB12-CD34-EF56-GH78")
        assertTrue(s is LicenseState.Active)
        assertEquals(2, (s as LicenseState.Active).maxDevices)
        assertNotNull(store.token)
    }

    @Test fun tokenForAnotherDeviceDoesNotUnlock() = runBlocking {
        val s = repo(MemStore(), transport(ok(token(iid = "bbbbbbbb-2222-4222-8222-222222222222")))).activate("MINO-AB12-CD34-EF56-GH78")
        assertEquals(LicenseState.Error(LicenseState.Reason.SERVER), s)
    }

    @Test fun offlineKeepsAccessOnlyWhileTokenValid() = runBlocking {
        val valid = MemStore().apply { save(token(), 1, 2) }
        assertTrue(repo(valid, transport(ApiResult.Network)).revalidate() is LicenseState.Active)

        val expired = MemStore().apply { save(token(exp = NOW - 1), 1, 2) }
        assertEquals(LicenseState.Error(LicenseState.Reason.NETWORK), repo(expired, transport(ApiResult.Network)).revalidate())
    }

    @Test fun revocationClearsCachedToken() = runBlocking {
        val store = MemStore().apply { save(token(), 1, 2) }
        assertEquals(LicenseState.Revoked, repo(store, transport(ApiResult.Fail("LICENSE_REVOKED"))).revalidate())
        assertNull(store.token)
    }

    @Test fun wrongKeyDuringActivationKeepsExistingLicense() = runBlocking {
        val store = MemStore().apply { save(token(), 1, 2) }
        repo(store, transport(ApiResult.Fail("INVALID_KEY"))).activate("MINO-AB12-CD34-EF56-GH78")
        assertNotNull(store.token)
    }
}
