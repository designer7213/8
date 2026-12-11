package com.mino.pooltrainer.license

/** Display format MINO-XXXX-XXXX-XXXX-XXXX using Crockford Base32 (no I, L, O, U). */
object LicenseKey {
    private const val ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
    private val PATTERN = Regex("^MINO(-[$ALPHABET]{4}){4}$")

    fun normalize(raw: String): String = raw.trim().uppercase().replace(" ", "")

    fun isWellFormed(raw: String): Boolean = PATTERN.matches(normalize(raw))
}
