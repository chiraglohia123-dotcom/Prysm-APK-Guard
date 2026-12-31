package com.pocketguard.antivirus.model

enum class Severity(val label: String, val rank: Int) {
    CLEAN("Clean", 0),
    LOW("Low", 1),
    MEDIUM("Medium", 2),
    HIGH("High", 3),
    CRITICAL("Critical", 4);

    companion object {
        fun fromScore(score: Int): Severity = when {
            score >= 85 -> CRITICAL
            score >= 60 -> HIGH
            score >= 35 -> MEDIUM
            score >= 15 -> LOW
            else -> CLEAN
        }
    }
}

enum class FindingCategory(val label: String) {
    SIGNATURE("Known Signature"),
    SPOOFED_TYPE("Disguised File"),
    DOUBLE_EXTENSION("Double Extension"),
    EXECUTABLE("Executable / Installer"),
    ENTROPY("Packing / Entropy"),
    ARCHIVE("Archive / APK Content"),
    SCRIPT("Suspicious Script"),
    PERMISSION("Permission Risk"),
    INSTALLER("Installer Source")
}

data class Finding(
    val id: String,
    val title: String,
    val description: String,
    val severity: Severity,
    val category: FindingCategory,
    val scoreImpact: Int
)

enum class FileType(val label: String, val isExecutableLike: Boolean, val isCompressedContainer: Boolean) {
    APK("Android Package (APK)", true, true),
    ZIP("ZIP Archive", false, true),
    DEX("Dalvik Executable (DEX)", true, false),
    ELF("Linux / Android Binary (ELF)", true, false),
    PE_EXE("Windows Executable (PE/MZ)", true, false),
    SHELL_SCRIPT("Shell Script", true, false),
    PDF("PDF Document", false, false),
    JPEG("JPEG Image", false, false),
    PNG("PNG Image", false, false),
    GIF("GIF Image", false, false),
    MP4("MP4 Video", false, false),
    TEXT("Text / Script", false, false),
    UNKNOWN("Unknown Binary", false, false)
}

data class FileScanResult(
    val id: String,
    val fileName: String,
    val displayPath: String,
    val filePath: String? = null,
    val contentUri: String? = null,
    val sizeBytes: Long,
    val sha256: String,
    val md5: String,
    val detectedType: FileType,
    val claimedExtension: String,
    val entropy: Double,
    val riskScore: Int,
    val severity: Severity,
    val findings: List<Finding>,
    val scannedAtMillis: Long,
    val skippedReason: String? = null,
    val quarantined: Boolean = false
) {
    val isThreat: Boolean get() = severity == Severity.HIGH || severity == Severity.CRITICAL
    val isSuspicious: Boolean get() = severity == Severity.LOW || severity == Severity.MEDIUM
}

data class AppRiskResult(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val apkPath: String,
    val apkSizeBytes: Long,
    val apkSha256: String,
    val installerPackage: String?,
    val isSystemApp: Boolean,
    val isDebuggable: Boolean,
    val targetSdk: Int,
    val dangerousPermissions: List<String>,
    val riskScore: Int,
    val severity: Severity,
    val findings: List<Finding>,
    val scannedAtMillis: Long
) {
    val isSideloaded: Boolean
        get() = !isSystemApp && installerPackage !in TRUSTED_INSTALLERS

    companion object {
        val TRUSTED_INSTALLERS = setOf(
            "com.android.vending",
            "com.google.android.feedback",
            "com.sec.android.app.samsungapps",
            "com.amazon.venezia",
            "com.huawei.appmarket"
        )
    }
}

data class ScanProgress(
    val isScanning: Boolean = false,
    val label: String = "",
    val phase: String = "",
    val currentItem: String = "",
    val scannedCount: Int = 0,
    val totalCount: Int = 0,
    val threatsFound: Int = 0,
    val overallFraction: Float? = null
) {
    val fraction: Float
        get() = overallFraction?.coerceIn(0f, 1f)
            ?: if (totalCount > 0) (scannedCount.toFloat() / totalCount).coerceIn(0f, 1f) else 0f
}

data class ScanSession(
    val id: String,
    val type: String,
    val timestampMillis: Long,
    val itemsScanned: Int,
    val threatsFound: Int,
    val suspiciousFound: Int,
    val durationMillis: Long
)

data class QuarantineItem(
    val id: String,
    val originalName: String,
    val originalPath: String,
    val quarantineFileName: String,
    val sha256: String,
    val sizeBytes: Long,
    val threatTitle: String,
    val severity: Severity,
    val quarantinedAtMillis: Long
)

data class ScannerSettings(
    val deepArchiveInspection: Boolean = true,
    val strictSideloadWarnings: Boolean = true,
    val maxFileSizeMb: Int = 0, // 0 = Unlimited
    val includeHiddenFiles: Boolean = true
) {
    val isUnlimitedFileSize: Boolean get() = maxFileSizeMb <= 0
    val maxFileSizeBytes: Long
        get() = if (maxFileSizeMb <= 0) Long.MAX_VALUE else maxFileSizeMb * 1024L * 1024L
}

enum class DashboardTab(val label: String) {
    SHIELD("Shield"),
    FILES("Files"),
    APPS("Apps"),
    TOOLS("Tools"),
    VAULT("Vault")
}

data class StorageVolumeInfo(
    val label: String,
    val path: String,
    val isRemovable: Boolean,
    val totalBytes: Long,
    val freeBytes: Long
) {
    val usedBytes: Long get() = (totalBytes - freeBytes).coerceAtLeast(0L)
    val usedFraction: Float get() = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
}

data class MemoryStats(
    val totalRamBytes: Long = 0L,
    val availableRamBytes: Long = 0L,
    val isLowMemory: Boolean = false,
    val appCacheBytes: Long = 0L,
    val sharedCacheBytes: Long = 0L,
    val storageVolumes: List<StorageVolumeInfo> = emptyList()
) {
    val totalCleanableCacheBytes: Long get() = appCacheBytes + sharedCacheBytes
    val usedRamBytes: Long get() = (totalRamBytes - availableRamBytes).coerceAtLeast(0L)
    val usedRamFraction: Float get() = if (totalRamBytes > 0L) (usedRamBytes.toFloat() / totalRamBytes).coerceIn(0f, 1f) else 0f
    val totalStorageBytes: Long get() = storageVolumes.sumOf { it.totalBytes }
    val freeStorageBytes: Long get() = storageVolumes.sumOf { it.freeBytes }
    val usedStorageFraction: Float
        get() = if (totalStorageBytes > 0L) ((totalStorageBytes - freeStorageBytes).toFloat() / totalStorageBytes).coerceIn(0f, 1f) else 0f
    val hasRemovableSd: Boolean get() = storageVolumes.any { it.isRemovable }
}

data class CacheCleanupResult(
    val bytesFreed: Long,
    val filesRemoved: Int,
    val appBytesFreed: Long,
    val sharedBytesFreed: Long,
    val hadStorageAccess: Boolean
)

data class RamCleanupResult(
    val appsStoppedCount: Int,
    val ramBeforeBytes: Long,
    val ramAfterBytes: Long,
    val totalRamBytes: Long,
    val ownHeapFreedBytes: Long = 0L,
    val restrictedByOs: Boolean = false,
    val androidReleaseLabel: String = ""
) {
    val reclaimedBytes: Long get() = (ramAfterBytes - ramBeforeBytes).coerceAtLeast(0L)
}

data class JunkFileItem(
    val path: String,
    val name: String,
    val sizeBytes: Long,
    val category: String
)

data class SecurityCheckItem(
    val id: String,
    val title: String,
    val detail: String,
    val passed: Boolean,
    val severity: Severity,
    val actionLabel: String? = null,
    val settingsAction: String? = null
)

data class DeviceSecurityReport(
    val score: Int,
    val checks: List<SecurityCheckItem>,
    val securityPatch: String,
    val checkedAtMillis: Long
)

data class UrlScanResult(
    val inputUrl: String,
    val normalizedHost: String,
    val riskScore: Int,
    val severity: Severity,
    val findings: List<Finding>
)
