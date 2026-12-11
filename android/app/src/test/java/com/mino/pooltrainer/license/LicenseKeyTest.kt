package com.mino.pooltrainer.license

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LicenseKeyTest {
    @Test fun acceptsWellFormedKey() = assertTrue(LicenseKey.isWellFormed("MINO-AB12-CD34-EF56-GH78"))

    @Test fun normalizesCaseAndSpaces() = assertTrue(LicenseKey.isWellFormed("  mino-ab12-cd34-ef56-gh78 "))

    @Test fun rejectsAmbiguousLetters() = assertFalse(LicenseKey.isWellFormed("MINO-AB1O-CD34-EF56-GH78"))

    @Test fun rejectsShortKey() = assertFalse(LicenseKey.isWellFormed("MINO-AB12-CD34-EF56"))

    @Test fun unconfiguredRepoNeverUnlocks() = runBlocking {
        val repo = UnconfiguredLicenseRepository()
        assertEquals(
            LicenseState.Error(LicenseState.Reason.SERVER_NOT_CONFIGURED),
            repo.activate("MINO-AB12-CD34-EF56-GH78"),
        )
        assertEquals(LicenseState.Unlicensed, repo.state.value)
    }
}
