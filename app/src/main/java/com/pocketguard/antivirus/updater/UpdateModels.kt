package com.pocketguard.antivirus.updater

import com.pocketguard.antivirus.scanner.MalwareSignature

data class AppReleaseManifest(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val sha256: String,
    val notes: String,
    val publishedAt: String
)

data class ParsedSignatureFeed(
    val version: String,
    val generatedAt: String,
    val sha256: Map<String, MalwareSignature>,
    val md5: Map<String, MalwareSignature>
)

data class UpdateConfig(
    val githubRepo: String = "",
    val definitionsUrl: String = "",
    val lastDefinitionsSyncMillis: Long = 0L
) {
    val resolvedVersionUrl: String?
        get() {
            val clean = githubRepo.trim().trim('/')
            if (!clean.matches(REPO_REGEX)) return null
            return "https://github.com/$clean/releases/latest/download/version.json"
        }

    val resolvedDefinitionsUrl: String?
        get() {
            val explicit = definitionsUrl.trim()
            if (explicit.isNotEmpty()) {
                return if (explicit.startsWith("https://")) explicit else null
            }
            val clean = githubRepo.trim().trim('/')
            if (!clean.matches(REPO_REGEX)) return null
            return "https://raw.githubusercontent.com/$clean/main/updates/signatures.json"
        }

    companion object {
        private val REPO_REGEX = Regex("^[A-Za-z0-9._-]+/[A-Za-z0-9._-]+$")
    }
}

sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data object Checking : AppUpdateState
    data class UpToDate(val currentVersionName: String) : AppUpdateState
    data class UpdateAvailable(val manifest: AppReleaseManifest) : AppUpdateState
    data class Downloading(val manifest: AppReleaseManifest, val progress: Float, val bytesRead: Long, val totalBytes: Long) : AppUpdateState
    data class ReadyToInstall(val manifest: AppReleaseManifest, val apkPath: String) : AppUpdateState
    data class Error(val message: String) : AppUpdateState
}
