package com.pocketguard.antivirus.data

import com.pocketguard.antivirus.model.ScanSession
import com.pocketguard.antivirus.model.ScannerSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ScanRepositoryTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun defaultSettingsUseUnlimitedFileSize() {
        val settings = ScannerSettings()
        assertEquals(0, settings.maxFileSizeMb)
        assertTrue(settings.isUnlimitedFileSize)
        assertEquals(Long.MAX_VALUE, settings.maxFileSizeBytes)
    }

    @Test
    fun customFileSizeComputesBytesAccurately() {
        val settings = ScannerSettings(maxFileSizeMb = 120)
        assertFalse(settings.isUnlimitedFileSize)
        assertEquals(120L * 1024L * 1024L, settings.maxFileSizeBytes)
    }

    @Test
    fun repositoryRoundTripsUnlimitedAndClampsCustomSizes() {
        val repo = ScanRepository(tempFolder.newFolder("repo1"))

        assertEquals(0, repo.loadSettings().maxFileSizeMb)

        repo.saveSettings(ScannerSettings(maxFileSizeMb = 250))
        assertEquals(250, repo.loadSettings().maxFileSizeMb)

        repo.saveSettings(ScannerSettings(maxFileSizeMb = 999))
        assertEquals(500, repo.loadSettings().maxFileSizeMb)

        repo.saveSettings(ScannerSettings(maxFileSizeMb = -5))
        assertEquals(0, repo.loadSettings().maxFileSizeMb)
        assertTrue(repo.loadSettings().isUnlimitedFileSize)
    }

    @Test
    fun clearHistoryRemovesAllSavedSessions() {
        val repo = ScanRepository(tempFolder.newFolder("repo2"))
        repo.recordSession(
            ScanSession(
                id = "s1",
                type = "Full Scan",
                timestampMillis = 1000L,
                itemsScanned = 42,
                threatsFound = 1,
                suspiciousFound = 2,
                durationMillis = 3500L
            )
        )
        assertEquals(1, repo.loadHistory().size)

        repo.clearHistory()
        assertTrue(repo.loadHistory().isEmpty())
    }
}
