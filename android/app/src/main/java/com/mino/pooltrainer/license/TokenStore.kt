package com.mino.pooltrainer.license

import android.content.Context

interface TokenStore {
    val token: String?
    val devicesUsed: Int
    val deviceLimit: Int
    fun save(token: String, devicesUsed: Int, deviceLimit: Int)
    fun clear()
}

/** App-private storage. Android Keystore wrapping is planned; the token is short-lived and signed either way. */
class PrefsTokenStore(context: Context) : TokenStore {
    private val prefs = context.getSharedPreferences("mino_license", Context.MODE_PRIVATE)
    override val token: String? get() = prefs.getString("token", null)
    override val devicesUsed: Int get() = prefs.getInt("devices_used", 0)
    override val deviceLimit: Int get() = prefs.getInt("device_limit", 0)

    override fun save(token: String, devicesUsed: Int, deviceLimit: Int) {
        prefs.edit().putString("token", token).putInt("devices_used", devicesUsed).putInt("device_limit", deviceLimit).apply()
    }

    override fun clear() {
        prefs.edit().clear().apply()
    }
}
