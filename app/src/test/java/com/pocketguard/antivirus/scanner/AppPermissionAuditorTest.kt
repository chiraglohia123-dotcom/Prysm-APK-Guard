package com.pocketguard.antivirus.scanner

import com.pocketguard.antivirus.model.Severity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppPermissionAuditorTest {

    private val signatures = SignatureDatabase()

    @Test
    fun `clean play store app has zero risk score`() {
        val result = AppPermissionAuditor.audit(
            packageName = "com.example.notes",
            appName = "Notes",
            versionName = "1.2.0",
            apkPath = "/data/app/notes.apk",
            apkSizeBytes = 2_000_000,
            apkSha256 = "0".repeat(64),
            installerPackage = "com.android.vending",
            isSystemApp = false,
            isDebuggable = false,
            targetSdk = 35,
            requestedPermissions = setOf("android.permission.INTERNET"),
            signatures = signatures
        )
        assertEquals(Severity.CLEAN, result.severity)
        assertEquals(0, result.riskScore)
    }

    @Test
    fun `sideloaded sms stealer triggers high risk`() {
        val result = AppPermissionAuditor.audit(
            packageName = "com.suspicious.bankupdate",
            appName = "Bank Update",
            versionName = "1.0",
            apkPath = "/data/app/fake.apk",
            apkSizeBytes = 1_500_000,
            apkSha256 = "1".repeat(64),
            installerPackage = null,
            isSystemApp = false,
            isDebuggable = true,
            targetSdk = 27,
            requestedPermissions = setOf(
                "android.permission.INTERNET",
                "android.permission.READ_SMS",
                "android.permission.RECEIVE_SMS",
                "android.permission.REQUEST_INSTALL_PACKAGES"
            ),
            signatures = signatures
        )
        assertTrue(result.riskScore >= 85)
        assertEquals(Severity.CRITICAL, result.severity)
        assertTrue(result.findings.any { it.id == "combo_sms_stealer" })
        assertTrue(result.findings.any { it.id == "combo_dropper" })
        assertTrue(result.findings.any { it.id == "app_debuggable" })
    }

    @Test
    fun `accessibility and overlay combo flagged high`() {
        val result = AppPermissionAuditor.audit(
            packageName = "com.overlay.test",
            appName = "Overlay Tool",
            versionName = "1.0",
            apkPath = "/data/app/overlay.apk",
            apkSizeBytes = 900_000,
            apkSha256 = "2".repeat(64),
            installerPackage = "com.android.vending",
            isSystemApp = false,
            isDebuggable = false,
            targetSdk = 34,
            requestedPermissions = setOf(
                "android.permission.BIND_ACCESSIBILITY_SERVICE",
                "android.permission.SYSTEM_ALERT_WINDOW"
            ),
            signatures = signatures
        )
        assertEquals(Severity.HIGH, result.severity)
        assertTrue(result.findings.any { it.id == "combo_overlay_trojan" })
    }

    @Test
    fun `known malicious apk hash is always critical`() {
        val result = AppPermissionAuditor.audit(
            packageName = "com.test.eicar",
            appName = "EICAR Sample",
            versionName = "1.0",
            apkPath = "/data/app/eicar.apk",
            apkSizeBytes = 68,
            apkSha256 = "275a021bbfb6489e54d471899f7db9d1663fc695ec2fe2a2c4538aabf651fd0f",
            installerPackage = "com.android.vending",
            isSystemApp = false,
            isDebuggable = false,
            targetSdk = 35,
            requestedPermissions = emptySet(),
            signatures = signatures
        )
        assertEquals(Severity.CRITICAL, result.severity)
        assertEquals(100, result.riskScore)
    }
}
