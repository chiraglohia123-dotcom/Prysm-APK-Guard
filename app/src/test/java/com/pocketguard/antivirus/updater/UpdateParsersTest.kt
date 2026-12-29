package com.pocketguard.antivirus.updater

import com.pocketguard.antivirus.model.Severity
import com.pocketguard.antivirus.scanner.HashUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class UpdateParsersTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `parseReleaseManifest accepts valid https manifest`() {
        val validSha = "a".repeat(64)
        val json = """
            {
              "versionCode": 3,
              "versionName": "1.2.0",
              "apkUrl": "https://github.com/example/PocketGuard/releases/download/v1.2.0/PocketGuard-1.2.0.apk",
              "sha256": "$validSha",
              "notes": "Security update"
            }
        """.trimIndent()

        val manifest = UpdateParsers.parseReleaseManifest(json).getOrThrow()
        assertEquals(3, manifest.versionCode)
        assertEquals("1.2.0", manifest.versionName)
        assertEquals(validSha, manifest.sha256)
        assertTrue(UpdateParsers.isNewerVersion(manifest.versionCode, 2))
        assertFalse(UpdateParsers.isNewerVersion(2, 2))
    }

    @Test
    fun `parseReleaseManifest rejects http url and bad hash`() {
        val httpJson = """
            {
              "versionCode": 3,
              "versionName": "1.2.0",
              "apkUrl": "http://example.com/app.apk",
              "sha256": "${"a".repeat(64)}"
            }
        """.trimIndent()
        assertTrue(UpdateParsers.parseReleaseManifest(httpJson).isFailure)

        val badHashJson = """
            {
              "versionCode": 3,
              "versionName": "1.2.0",
              "apkUrl": "https://example.com/app.apk",
              "sha256": "not-a-sha"
            }
        """.trimIndent()
        assertTrue(UpdateParsers.parseReleaseManifest(badHashJson).isFailure)
    }

    @Test
    fun `parseSignatureFeed filters empty file hash and invalid entries`() {
        val goodHash = "1".repeat(64)
        val emptyHash = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"
        val json = """
            {
              "version": "2026.12.29",
              "sha256": [
                { "hash": "$goodHash", "name": "Android.TestThreat", "severity": "HIGH" },
                { "hash": "$emptyHash", "name": "ShouldIgnoreEmpty" },
                { "hash": "invalid", "name": "ShouldIgnoreBad" }
              ],
              "md5": [
                { "hash": "${"b".repeat(32)}", "name": "TestMd5" }
              ]
            }
        """.trimIndent()

        val feed = UpdateParsers.parseSignatureFeed(json).getOrThrow()
        assertEquals("2026.12.29", feed.version)
        assertEquals(1, feed.sha256.size)
        assertEquals(Severity.HIGH, feed.sha256[goodHash]?.severity)
        assertEquals(1, feed.md5.size)
    }

    @Test
    fun `verifySha256 matches exact file digest`() {
        val file = tempFolder.newFile("sample.bin")
        val data = "pocketguard-update-check".toByteArray()
        file.writeBytes(data)
        val expected = HashUtils.sha256Hex(data)

        assertTrue(UpdateParsers.verifySha256(file, expected))
        assertFalse(UpdateParsers.verifySha256(file, "0".repeat(64)))
    }

    @Test
    fun `updateConfig resolves github urls safely`() {
        val config = UpdateConfig(githubRepo = "alice/PocketGuard")
        assertEquals(
            "https://github.com/alice/PocketGuard/releases/latest/download/version.json",
            config.resolvedVersionUrl
        )
        assertEquals(
            "https://raw.githubusercontent.com/alice/PocketGuard/main/updates/signatures.json",
            config.resolvedDefinitionsUrl
        )

        val insecureCustom = UpdateConfig(definitionsUrl = "http://insecure.example/feed.json")
        assertEquals(null, insecureCustom.resolvedDefinitionsUrl)
    }

    @Test
    fun `signatureFeedStore persists and merges into database`() {
        val dir = tempFolder.newFolder("files")
        val store = SignatureFeedStore(dir)
        val customHash = "9".repeat(64)
        val feedJson = """
            {
              "version": "2026.12.29",
              "sha256": [
                { "hash": "$customHash", "name": "Android.CloudFeedSample", "family": "Trojan" }
              ]
            }
        """.trimIndent()

        store.saveFeedJson(feedJson).getOrThrow()
        val db = store.loadSignatureDatabase()
        assertEquals("2026.12.29 (online)", db.version)
        assertEquals("Android.CloudFeedSample", db.lookupSha256(customHash)?.name)
        // Built-in EICAR remains intact after merge
        assertEquals(
            "EICAR-Test-File",
            db.lookupSha256("275a021bbfb6489e54d471899f7db9d1663fc695ec2fe2a2c4538aabf651fd0f")?.name
        )
    }

    @Test
    fun `isDefinitionsSyncDue respects toggle repo and interval`() {
        val now = 1_700_000_000_000L
        val hour = 60L * 60L * 1000L

        val disabled = UpdateConfig(
            githubRepo = "chiraglohia123-dotcom/Prysm-APK-Guard",
            autoUpdateDefinitions = false
        )
        assertFalse(disabled.isDefinitionsSyncDue(now))

        val noSource = UpdateConfig(autoUpdateDefinitions = true)
        assertFalse(noSource.isDefinitionsSyncDue(now))

        val neverSynced = UpdateConfig(
            githubRepo = "chiraglohia123-dotcom/Prysm-APK-Guard",
            autoUpdateDefinitions = true,
            lastDefinitionsSyncMillis = 0L
        )
        assertTrue(neverSynced.isDefinitionsSyncDue(now))

        val fresh = neverSynced.copy(
            lastDefinitionsSyncMillis = now - 6 * hour,
            autoUpdateIntervalHours = 24
        )
        assertFalse(fresh.isDefinitionsSyncDue(now))

        val stale = neverSynced.copy(
            lastDefinitionsSyncMillis = now - 25 * hour,
            autoUpdateIntervalHours = 24
        )
        assertTrue(stale.isDefinitionsSyncDue(now))
    }

    @Test
    fun `scanRepository persists auto update configuration`() {
        val dir = tempFolder.newFolder("repo")
        val repo = com.pocketguard.antivirus.data.ScanRepository(dir)
        val saved = UpdateConfig(
            githubRepo = "chiraglohia123-dotcom/Prysm-APK-Guard",
            definitionsUrl = "",
            lastDefinitionsSyncMillis = 123456L,
            autoUpdateDefinitions = true,
            autoUpdateWifiOnly = false,
            autoUpdateIntervalHours = 12,
            lastAutoSyncAttemptMillis = 123456L,
            lastAutoSyncResult = "Auto-updated to v2026.12.29"
        )
        repo.saveUpdateConfig(saved)
        val loaded = repo.loadUpdateConfig("")
        assertEquals(saved, loaded)
    }
}
