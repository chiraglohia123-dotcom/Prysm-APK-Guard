package com.pocketguard.antivirus.scanner

import android.app.KeyguardManager
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import com.pocketguard.antivirus.model.DeviceSecurityReport
import com.pocketguard.antivirus.model.SecurityCheckItem
import com.pocketguard.antivirus.model.Severity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Evaluates real Android device security posture (screen lock, USB debugging,
 * root indicators, storage encryption, OS security patch age, and active VPN).
 */
class DeviceSecurityAuditor(private val context: Context) {

    fun runAudit(hasStorageAccess: Boolean): DeviceSecurityReport {
        val checks = mutableListOf<SecurityCheckItem>()

        // 1. Device screen lock
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val lockSecure = km?.isDeviceSecure == true
        checks.add(
            SecurityCheckItem(
                id = "sec_lock",
                title = "Screen Lock Protection",
                detail = if (lockSecure) "PIN, pattern, password, or biometric lock is enabled." else "No secure screen lock set. Anyone can access your phone.",
                passed = lockSecure,
                severity = if (lockSecure) Severity.CLEAN else Severity.HIGH,
                actionLabel = if (!lockSecure) "Set Lock" else null,
                settingsAction = Settings.ACTION_SECURITY_SETTINGS
            )
        )

        // 2. USB Debugging (ADB)
        val adbEnabled = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1
        }.getOrDefault(false)
        checks.add(
            SecurityCheckItem(
                id = "sec_adb",
                title = "USB Debugging (ADB)",
                detail = if (!adbEnabled) "Disabled — safer against unauthorized USB access." else "Enabled — turn off when you are not developing or debugging.",
                passed = !adbEnabled,
                severity = if (!adbEnabled) Severity.CLEAN else Severity.MEDIUM,
                actionLabel = if (adbEnabled) "Open Dev" else null,
                settingsAction = Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS
            )
        )

        // 3. Root / su binary indicators
        val rootPaths = listOf(
            "/system/bin/su", "/system/xbin/su", "/sbin/su",
            "/data/local/su", "/data/local/bin/su", "/system/app/Superuser.apk"
        )
        val foundSu = rootPaths.firstOrNull { File(it).exists() }
        val testKeys = Build.TAGS?.contains("test-keys") == true
        val looksRooted = foundSu != null || testKeys
        checks.add(
            SecurityCheckItem(
                id = "sec_root",
                title = "System Integrity / Root Check",
                detail = if (!looksRooted) {
                    "No common root binaries or test-key builds detected."
                } else {
                    "Indicator found (${foundSu ?: "test-keys build"}). Rooted devices weaken Android app isolation."
                },
                passed = !looksRooted,
                severity = if (!looksRooted) Severity.CLEAN else Severity.HIGH
            )
        )

        // 4. Storage Encryption
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
        val encStatus = runCatching { dpm?.storageEncryptionStatus ?: DevicePolicyManager.ENCRYPTION_STATUS_UNSUPPORTED }
            .getOrDefault(DevicePolicyManager.ENCRYPTION_STATUS_UNSUPPORTED)
        val isEncrypted = encStatus == DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE ||
            encStatus == DevicePolicyManager.ENCRYPTION_STATUS_ACTIVE_PER_USER
        checks.add(
            SecurityCheckItem(
                id = "sec_encryption",
                title = "Storage Encryption",
                detail = if (isEncrypted) "Device storage is encrypted." else "Encryption status could not be confirmed active.",
                passed = isEncrypted,
                severity = if (isEncrypted) Severity.CLEAN else Severity.MEDIUM,
                actionLabel = if (!isEncrypted) "Security" else null,
                settingsAction = Settings.ACTION_SECURITY_SETTINGS
            )
        )

        // 5. OS Security Patch age
        val patch = Build.VERSION.SECURITY_PATCH ?: ""
        val patchAgeDays = computePatchAgeDays(patch)
        val patchOk = patchAgeDays in 0..180
        checks.add(
            SecurityCheckItem(
                id = "sec_patch",
                title = "Android Security Patch",
                detail = when {
                    patch.isBlank() -> "Security patch level unavailable."
                    patchOk -> "Patch $patch ($patchAgeDays days old)."
                    patchAgeDays > 180 -> "Patch $patch is $patchAgeDays days old. Check for OS updates."
                    else -> "Patch level: $patch."
                },
                passed = patchAgeDays in 0..180,
                severity = when {
                    patchAgeDays > 365 -> Severity.HIGH
                    patchAgeDays > 180 -> Severity.MEDIUM
                    else -> Severity.CLEAN
                },
                actionLabel = if (!patchOk) "Updates" else null,
                settingsAction = Settings.ACTION_SETTINGS
            )
        )

        // 6. Active VPN indicator (informational bonus)
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val vpnActive = cm?.activeNetwork?.let { net ->
            cm.getNetworkCapabilities(net)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
        } == true
        checks.add(
            SecurityCheckItem(
                id = "sec_vpn",
                title = "VPN / Encrypted Tunnel",
                detail = if (vpnActive) "An active VPN tunnel is protecting network traffic." else "No VPN active. Consider one on public Wi-Fi networks.",
                passed = vpnActive,
                severity = if (vpnActive) Severity.CLEAN else Severity.LOW,
                actionLabel = if (!vpnActive) "VPN" else null,
                settingsAction = Settings.ACTION_VPN_SETTINGS
            )
        )

        // 7. Full storage protection permission
        checks.add(
            SecurityCheckItem(
                id = "sec_storage_perm",
                title = "Full Storage Scan Access",
                detail = if (hasStorageAccess) "Enabled — one-click Internal + SD Card scans are ready." else "Optional: enable to unlock one-click full storage scans and Quarantine.",
                passed = hasStorageAccess,
                severity = if (hasStorageAccess) Severity.CLEAN else Severity.LOW
            )
        )

        val weightedPenalty: Int = checks.sumOf { item ->
            when {
                item.passed -> 0
                item.severity == Severity.HIGH -> 24
                item.severity == Severity.MEDIUM -> 14
                item.severity == Severity.LOW -> 6
                else -> 0
            }.toInt()
        }
        val score = (100 - weightedPenalty).coerceIn(10, 100)

        return DeviceSecurityReport(
            score = score,
            checks = checks,
            securityPatch = patch.ifBlank { "Unknown" },
            checkedAtMillis = System.currentTimeMillis()
        )
    }

    private fun computePatchAgeDays(patch: String): Int {
        if (patch.isBlank()) return -1
        return runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val patchDate = fmt.parse(patch) ?: return -1
            val diff = System.currentTimeMillis() - patchDate.time
            (diff / (24L * 60L * 60L * 1000L)).toInt()
        }.getOrDefault(-1)
    }
}
