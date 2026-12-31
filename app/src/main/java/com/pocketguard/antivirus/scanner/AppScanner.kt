package com.pocketguard.antivirus.scanner

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.pocketguard.antivirus.model.AppRiskResult
import com.pocketguard.antivirus.model.ScanProgress
import com.pocketguard.antivirus.model.ScannerSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.coroutineContext

class AppScanner(
    private val context: Context,
    private val signatures: SignatureDatabase = SignatureDatabase()
) {
    suspend fun scanInstalledApps(
        includeSystemApps: Boolean = false,
        settings: ScannerSettings = ScannerSettings(),
        onProgress: (ScanProgress) -> Unit
    ): List<AppRiskResult> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val packages = getInstalledPackagesCompat(pm).filter { pkgInfo ->
            val appInfo = pkgInfo.applicationInfo ?: return@filter false
            if (pkgInfo.packageName == context.packageName) return@filter false
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            includeSystemApps || !isSystem
        }

        val results = mutableListOf<AppRiskResult>()
        var threats = 0

        packages.forEachIndexed { index, pkgInfo ->
            coroutineContext.ensureActive()
            val appInfo = pkgInfo.applicationInfo ?: return@forEachIndexed
            val label = runCatching { pm.getApplicationLabel(appInfo).toString() }.getOrDefault(pkgInfo.packageName)

            onProgress(
                ScanProgress(
                    isScanning = true,
                    label = "Auditing installed apps",
                    currentItem = label,
                    scannedCount = index,
                    totalCount = packages.size,
                    threatsFound = threats
                )
            )

            val apkPath = appInfo.sourceDir ?: ""
            val apkFile = File(apkPath)
            val apkSize = if (apkFile.exists()) apkFile.length() else 0L
            val apkHash = if (apkFile.exists() && apkFile.canRead() && apkSize <= settings.maxFileSizeBytes) {
                runCatching { apkFile.inputStream().buffered().use { HashUtils.sha256Stream(it) } }.getOrDefault("")
            } else {
                ""
            }

            val installer = getInstallerPackageCompat(pm, pkgInfo.packageName)
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isDebuggable = (appInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
            val requestedPerms = pkgInfo.requestedPermissions?.toSet().orEmpty()

            val result = AppPermissionAuditor.audit(
                packageName = pkgInfo.packageName,
                appName = label,
                versionName = pkgInfo.versionName ?: "unknown",
                apkPath = apkPath,
                apkSizeBytes = apkSize,
                apkSha256 = apkHash,
                installerPackage = installer,
                isSystemApp = isSystem,
                isDebuggable = isDebuggable,
                targetSdk = appInfo.targetSdkVersion,
                requestedPermissions = requestedPerms,
                signatures = signatures,
                strictSideloadWarnings = settings.strictSideloadWarnings
            )
            if (result.riskScore >= 60) threats++
            results.add(result)
        }

        onProgress(
            ScanProgress(
                isScanning = false,
                label = "Auditing installed apps",
                currentItem = "Complete",
                scannedCount = packages.size,
                totalCount = packages.size,
                threatsFound = threats
            )
        )

        results.sortedWith(compareByDescending<AppRiskResult> { it.riskScore }.thenBy { it.appName.lowercase() })
    }

    @Suppress("DEPRECATION")
    private fun getInstalledPackagesCompat(pm: PackageManager) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()))
        } else {
            pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
        }

    @Suppress("DEPRECATION")
    private fun getInstallerPackageCompat(pm: PackageManager, packageName: String): String? =
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                pm.getInstallSourceInfo(packageName).installingPackageName
            } else {
                pm.getInstallerPackageName(packageName)
            }
        }.getOrNull()
}
