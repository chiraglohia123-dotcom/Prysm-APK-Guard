package com.pocketguard.antivirus.data

import com.pocketguard.antivirus.model.FileScanResult
import com.pocketguard.antivirus.model.FileType
import com.pocketguard.antivirus.model.Finding
import com.pocketguard.antivirus.model.FindingCategory
import com.pocketguard.antivirus.model.Severity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class QuarantineManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `quarantine moves file removes original and supports restore and delete`() {
        val appFilesDir = tempFolder.newFolder("files")
        val downloadDir = tempFolder.newFolder("downloads")
        val sampleFile = File(downloadDir, "bad_script.sh").apply {
            writeText("#!/bin/sh\necho test\n")
        }

        val manager = QuarantineManager(appFilesDir)
        val scanResult = FileScanResult(
            id = "scan-1",
            fileName = sampleFile.name,
            displayPath = sampleFile.absolutePath,
            filePath = sampleFile.absolutePath,
            sizeBytes = sampleFile.length(),
            sha256 = "abc123",
            md5 = "def456",
            detectedType = FileType.SHELL_SCRIPT,
            claimedExtension = "sh",
            entropy = 3.5,
            riskScore = 80,
            severity = Severity.HIGH,
            findings = listOf(
                Finding(
                    id = "f1",
                    title = "Suspicious dropper",
                    description = "test",
                    severity = Severity.HIGH,
                    category = FindingCategory.SCRIPT,
                    scoreImpact = 80
                )
            ),
            scannedAtMillis = 1000L
        )

        val quarantined = manager.quarantineFile(scanResult).getOrThrow()
        assertFalse(sampleFile.exists())
        assertEquals(1, manager.listItems().size)
        assertEquals("bad_script.sh", manager.listItems().first().originalName)

        // Restore back to original path
        val restored = manager.restoreItem(quarantined).getOrThrow()
        assertTrue(restored.exists())
        assertTrue(manager.listItems().isEmpty())

        // Re-quarantine and permanently delete
        val second = manager.quarantineFile(scanResult).getOrThrow()
        assertFalse(restored.exists())
        assertTrue(manager.deleteItem(second))
        assertTrue(manager.listItems().isEmpty())
    }
}
