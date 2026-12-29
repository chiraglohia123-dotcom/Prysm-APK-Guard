package com.pocketguard.antivirus.updater

import com.pocketguard.antivirus.model.Severity
import com.pocketguard.antivirus.scanner.HashUtils
import com.pocketguard.antivirus.scanner.MalwareSignature
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/**
 * Pure Kotlin/JVM parser and validator for remote `version.json` manifests
 * and `signatures.json` threat-intelligence feeds. Enforces HTTPS URLs, valid
 * cryptographic hashes, and rejects empty-file hashes.
 */
object UpdateParsers {
    private val SHA256_REGEX = Regex("^[0-9a-f]{64}$")
    private val MD5_REGEX = Regex("^[0-9a-f]{32}$")
    private const val EMPTY_SHA256 = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"
    private const val EMPTY_MD5 = "d41d8cd98f00b204e9800998ecf8427e"

    fun isNewerVersion(remoteVersionCode: Int, currentVersionCode: Int): Boolean =
        remoteVersionCode > currentVersionCode

    fun parseReleaseManifest(jsonText: String): Result<AppReleaseManifest> = runCatching {
        val obj = JSONObject(jsonText)
        val versionCode = obj.getInt("versionCode")
        val versionName = obj.getString("versionName").trim()
        val apkUrl = obj.getString("apkUrl").trim()
        val sha256 = obj.getString("sha256").trim().lowercase()
        val notes = obj.optString("notes", "").trim()
        val publishedAt = obj.optString("publishedAt", "").trim()

        require(versionCode > 0) { "versionCode must be positive" }
        require(versionName.isNotEmpty()) { "versionName is required" }
        require(apkUrl.startsWith("https://")) { "apkUrl must use HTTPS" }
        require(SHA256_REGEX.matches(sha256)) { "Invalid SHA-256 checksum in release manifest" }

        AppReleaseManifest(
            versionCode = versionCode,
            versionName = versionName,
            apkUrl = apkUrl,
            sha256 = sha256,
            notes = notes,
            publishedAt = publishedAt
        )
    }

    fun parseSignatureFeed(jsonText: String): Result<ParsedSignatureFeed> = runCatching {
        val obj = JSONObject(jsonText)
        val version = obj.optString("version", "").trim().ifEmpty { "custom" }
        val generatedAt = obj.optString("generatedAt", "").trim()

        val shaMap = parseHashArray(
            array = obj.optJSONArray("sha256"),
            regex = SHA256_REGEX,
            excludedHash = EMPTY_SHA256,
            prefix = "feed_sha256"
        )
        val md5Map = parseHashArray(
            array = obj.optJSONArray("md5"),
            regex = MD5_REGEX,
            excludedHash = EMPTY_MD5,
            prefix = "feed_md5"
        )

        require(shaMap.isNotEmpty() || md5Map.isNotEmpty()) {
            "Signature feed contains no valid SHA-256 or MD5 hashes"
        }

        ParsedSignatureFeed(
            version = version,
            generatedAt = generatedAt,
            sha256 = shaMap,
            md5 = md5Map
        )
    }

    private fun parseHashArray(
        array: JSONArray?,
        regex: Regex,
        excludedHash: String,
        prefix: String
    ): Map<String, MalwareSignature> {
        if (array == null) return emptyMap()
        val result = LinkedHashMap<String, MalwareSignature>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val hash = item.optString("hash", "").trim().lowercase()
            if (!regex.matches(hash) || hash == excludedHash) continue

            val name = item.optString("name", "Malware.FeedEntry").trim().ifEmpty { "Malware.FeedEntry" }
            val family = item.optString("family", "OnlineFeed").trim().ifEmpty { "OnlineFeed" }
            val description = item.optString("description", "Matched online threat-intelligence hash feed.")
                .trim()
                .ifEmpty { "Matched online threat-intelligence hash feed." }
            val severity = runCatching {
                Severity.valueOf(item.optString("severity", "CRITICAL").uppercase())
            }.getOrDefault(Severity.CRITICAL)

            result[hash] = MalwareSignature(
                id = "${prefix}_${hash.take(12)}",
                name = name,
                family = family,
                description = description,
                severity = severity
            )
        }
        return result
    }

    fun verifySha256(file: File, expectedHex: String): Boolean {
        val normalizedExpected = expectedHex.trim().lowercase()
        if (!SHA256_REGEX.matches(normalizedExpected) || !file.exists()) return false
        val actualHex = file.inputStream().buffered().use { HashUtils.sha256Stream(it) }
        return MessageDigest.isEqual(
            actualHex.toByteArray(Charsets.US_ASCII),
            normalizedExpected.toByteArray(Charsets.US_ASCII)
        )
    }
}
