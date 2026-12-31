package com.pocketguard.antivirus.data

import com.pocketguard.antivirus.model.ScanSession
import com.pocketguard.antivirus.model.ScannerSettings
import com.pocketguard.antivirus.updater.UpdateConfig
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Lightweight JSON persistence for scan history, scanner preferences, and online update settings.
 */
class ScanRepository(baseDir: File) {
    private val historyFile = File(baseDir, "scan_history.json")
    private val settingsFile = File(baseDir, "scanner_settings.json")
    private val updateConfigFile = File(baseDir, "update_config.json")

    @Synchronized
    fun loadHistory(): List<ScanSession> {
        if (!historyFile.exists()) return emptyList()
        return runCatching {
            val array = JSONArray(historyFile.readText())
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        ScanSession(
                            id = obj.getString("id"),
                            type = obj.getString("type"),
                            timestampMillis = obj.getLong("timestampMillis"),
                            itemsScanned = obj.getInt("itemsScanned"),
                            threatsFound = obj.getInt("threatsFound"),
                            suspiciousFound = obj.getInt("suspiciousFound"),
                            durationMillis = obj.getLong("durationMillis")
                        )
                    )
                }
            }.sortedByDescending { it.timestampMillis }
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun recordSession(session: ScanSession): List<ScanSession> {
        val updated = (listOf(session) + loadHistory()).take(40)
        val array = JSONArray()
        for (s in updated) {
            array.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("type", s.type)
                    put("timestampMillis", s.timestampMillis)
                    put("itemsScanned", s.itemsScanned)
                    put("threatsFound", s.threatsFound)
                    put("suspiciousFound", s.suspiciousFound)
                    put("durationMillis", s.durationMillis)
                }
            )
        }
        historyFile.writeText(array.toString(2))
        return updated
    }

    @Synchronized
    fun clearHistory() {
        if (historyFile.exists()) historyFile.delete()
    }

    @Synchronized
    fun loadSettings(): ScannerSettings {
        if (!settingsFile.exists()) return ScannerSettings()
        return runCatching {
            val obj = JSONObject(settingsFile.readText())
            val rawMb = obj.optInt("maxFileSizeMb", 0)
            ScannerSettings(
                deepArchiveInspection = obj.optBoolean("deepArchiveInspection", true),
                strictSideloadWarnings = obj.optBoolean("strictSideloadWarnings", true),
                maxFileSizeMb = if (rawMb <= 0) 0 else rawMb.coerceIn(10, 500),
                includeHiddenFiles = obj.optBoolean("includeHiddenFiles", true)
            )
        }.getOrDefault(ScannerSettings())
    }

    @Synchronized
    fun saveSettings(settings: ScannerSettings) {
        val obj = JSONObject().apply {
            put("deepArchiveInspection", settings.deepArchiveInspection)
            put("strictSideloadWarnings", settings.strictSideloadWarnings)
            put("maxFileSizeMb", settings.maxFileSizeMb)
            put("includeHiddenFiles", settings.includeHiddenFiles)
        }
        settingsFile.writeText(obj.toString(2))
    }

    @Synchronized
    fun loadUpdateConfig(defaultGithubRepo: String): UpdateConfig {
        if (!updateConfigFile.exists()) {
            return UpdateConfig(githubRepo = defaultGithubRepo)
        }
        return runCatching {
            val obj = JSONObject(updateConfigFile.readText())
            UpdateConfig(
                githubRepo = obj.optString("githubRepo", defaultGithubRepo),
                definitionsUrl = obj.optString("definitionsUrl", ""),
                lastDefinitionsSyncMillis = obj.optLong("lastDefinitionsSyncMillis", 0L),
                autoUpdateDefinitions = obj.optBoolean("autoUpdateDefinitions", true),
                autoUpdateWifiOnly = obj.optBoolean("autoUpdateWifiOnly", true),
                autoUpdateIntervalHours = obj.optInt("autoUpdateIntervalHours", 24).coerceIn(1, 720),
                lastAutoSyncAttemptMillis = obj.optLong("lastAutoSyncAttemptMillis", 0L),
                lastAutoSyncResult = obj.optString("lastAutoSyncResult", "")
            )
        }.getOrDefault(UpdateConfig(githubRepo = defaultGithubRepo))
    }

    @Synchronized
    fun saveUpdateConfig(config: UpdateConfig) {
        val obj = JSONObject().apply {
            put("githubRepo", config.githubRepo.trim())
            put("definitionsUrl", config.definitionsUrl.trim())
            put("lastDefinitionsSyncMillis", config.lastDefinitionsSyncMillis)
            put("autoUpdateDefinitions", config.autoUpdateDefinitions)
            put("autoUpdateWifiOnly", config.autoUpdateWifiOnly)
            put("autoUpdateIntervalHours", config.normalizedIntervalHours)
            put("lastAutoSyncAttemptMillis", config.lastAutoSyncAttemptMillis)
            put("lastAutoSyncResult", config.lastAutoSyncResult)
        }
        updateConfigFile.writeText(obj.toString(2))
    }
}
