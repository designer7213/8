package com.mino.pooltrainer.license

import android.content.Context
import java.util.UUID

/** App-generated installation identifier (no hardware fingerprinting). Keystore protection comes in Phase 5. */
object InstallationId {
    private const val PREFS = "mino_install"
    private const val KEY = "installation_id"

    fun get(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.getString(KEY, null)
            ?: UUID.randomUUID().toString().also { prefs.edit().putString(KEY, it).apply() }
    }
}
