package com.pocketguard.antivirus.updater

import com.pocketguard.antivirus.scanner.SignatureDatabase
import java.io.File

/**
 * Persists downloaded online signature definitions locally inside app-private storage
 * and merges them into the active offline SignatureDatabase.
 */
class SignatureFeedStore(baseDir: File) {
    private val defsDir = File(baseDir, "definitions").apply { mkdirs() }
    private val feedFile = File(defsDir, "signatures.json")

    @Synchronized
    fun saveFeedJson(jsonText: String): Result<ParsedSignatureFeed> {
        val parsed = UpdateParsers.parseSignatureFeed(jsonText)
        return parsed.onSuccess {
            defsDir.mkdirs()
            val temp = File(defsDir, "signatures.json.tmp")
            temp.writeText(jsonText)
            if (!temp.renameTo(feedFile)) {
                feedFile.writeText(jsonText)
                temp.delete()
            }
        }
    }

    @Synchronized
    fun loadCachedFeed(): ParsedSignatureFeed? {
        if (!feedFile.exists()) return null
        return runCatching {
            UpdateParsers.parseSignatureFeed(feedFile.readText()).getOrNull()
        }.getOrNull()
    }

    @Synchronized
    fun loadSignatureDatabase(): SignatureDatabase {
        val cached = loadCachedFeed()
        return if (cached != null) {
            SignatureDatabase(
                extraSha256 = cached.sha256,
                extraMd5 = cached.md5,
                feedVersion = cached.version
            )
        } else {
            SignatureDatabase()
        }
    }
}
