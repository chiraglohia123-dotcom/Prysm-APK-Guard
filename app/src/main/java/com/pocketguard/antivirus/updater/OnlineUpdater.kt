package com.pocketguard.antivirus.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * HTTPS-only updater for PrysmApkGuard APK releases and online threat-signature feeds.
 * Always verifies the downloaded APK's SHA-256 checksum before launching the installer.
 */
class OnlineUpdater(private val context: Context) {
    private val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }

    suspend fun fetchReleaseManifest(url: String): Result<AppReleaseManifest> = withContext(Dispatchers.IO) {
        fetchHttpsText(url, maxBytes = 1024 * 1024).mapCatching { body ->
            UpdateParsers.parseReleaseManifest(body).getOrThrow()
        }
    }

    suspend fun fetchDefinitionsJson(url: String): Result<String> = withContext(Dispatchers.IO) {
        fetchHttpsText(url, maxBytes = 10 * 1024 * 1024)
    }

    suspend fun downloadAndVerifyApk(
        manifest: AppReleaseManifest,
        onProgress: (progress: Float, bytesRead: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            check(com.pocketguard.antivirus.BuildConfig.ENABLE_SELF_UPDATE) { "In-app APK updates are disabled on Google Play builds." }
            require(manifest.apkUrl.startsWith("https://")) { "APK download URL must use HTTPS" }
            updatesDir.mkdirs()
            // Remove stale APK files before saving the new update
            updatesDir.listFiles()?.forEach { if (it.isFile) it.delete() }

            val target = File(updatesDir, "PrysmApkGuard-${manifest.versionName}.apk")
            val temp = File(updatesDir, "download.apk.part")

            val conn = openHttpsConnection(manifest.apkUrl)
            try {
                val status = conn.responseCode
                if (status !in 200..299) {
                    throw IllegalStateException("Server returned HTTP $status while downloading APK")
                }
                val total = conn.contentLengthLong
                val maxApkBytes = 60L * 1024 * 1024
                if (total > maxApkBytes) {
                    throw IllegalStateException("Update APK exceeds 60 MB safety limit")
                }

                var readTotal = 0L
                val buffer = ByteArray(32 * 1024)
                conn.inputStream.buffered().use { input ->
                    temp.outputStream().buffered().use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            readTotal += read
                            if (readTotal > maxApkBytes) {
                                throw IllegalStateException("Update APK exceeds 60 MB safety limit")
                            }
                            output.write(buffer, 0, read)
                            val frac = if (total > 0L) (readTotal.toFloat() / total).coerceIn(0f, 1f) else 0f
                            onProgress(frac, readTotal, total)
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }

            if (!UpdateParsers.verifySha256(temp, manifest.sha256)) {
                temp.delete()
                throw SecurityException("SHA-256 verification failed! Update discarded for safety.")
            }

            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
            target
        }
    }

    fun canInstallPackages(): Boolean {
        if (!com.pocketguard.antivirus.BuildConfig.ENABLE_SELF_UPDATE) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun launchInstallUnknownAppsSettings() {
        if (!com.pocketguard.antivirus.BuildConfig.ENABLE_SELF_UPDATE) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    fun launchApkInstaller(apkFile: File): Result<Unit> = runCatching {
        check(com.pocketguard.antivirus.BuildConfig.ENABLE_SELF_UPDATE) { "In-app APK updates are disabled on Google Play builds." }
        require(apkFile.exists()) { "Downloaded APK is missing. Please download again." }
        val authority = "${context.packageName}.fileprovider"
        val contentUri = FileProvider.getUriForFile(context, authority, apkFile)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun fetchHttpsText(url: String, maxBytes: Int): Result<String> = runCatching {
        require(url.startsWith("https://")) { "Update URL must use HTTPS" }
        val conn = openHttpsConnection(url)
        try {
            val status = conn.responseCode
            if (status !in 200..299) {
                throw IllegalStateException("Server returned HTTP $status")
            }
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            conn.inputStream.buffered().use { input ->
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    if (out.size() + read > maxBytes) {
                        throw IllegalStateException("Response exceeds size limit")
                    }
                    out.write(buffer, 0, read)
                }
            }
            out.toString(Charsets.UTF_8.name())
        } finally {
            conn.disconnect()
        }
    }

    private fun openHttpsConnection(urlString: String): HttpURLConnection {
        val url = URL(urlString)
        require(url.protocol.equals("https", ignoreCase = true)) { "Only HTTPS connections are allowed" }
        return (url.openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 15_000
            readTimeout = 25_000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "PrysmApkGuard-Android")
        }
    }
}
