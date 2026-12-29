package com.pocketguard.antivirus.scanner

import com.pocketguard.antivirus.model.AppRiskResult
import com.pocketguard.antivirus.model.Finding
import com.pocketguard.antivirus.model.FindingCategory
import com.pocketguard.antivirus.model.Severity

/**
 * Pure Kotlin/JVM permission & APK metadata auditor. Evaluates individual dangerous
 * permissions, high-risk combinations (banking trojan, OTP stealer, stalkerware, dropper),
 * installer provenance, debuggability, and signature matches.
 */
object AppPermissionAuditor {
    val HIGH_RISK_PERMISSIONS = mapOf(
        "android.permission.BIND_ACCESSIBILITY_SERVICE" to "Can read screen content and tap UI automatically",
        "android.permission.SYSTEM_ALERT_WINDOW" to "Can draw overlays on top of other apps (e.g., banking screens)",
        "android.permission.REQUEST_INSTALL_PACKAGES" to "Can prompt installation of additional APK files",
        "android.permission.READ_SMS" to "Can read incoming SMS messages including OTP codes",
        "android.permission.RECEIVE_SMS" to "Can intercept incoming SMS messages in real time",
        "android.permission.SEND_SMS" to "Can send SMS messages (potential premium-SMS abuse)",
        "android.permission.READ_CALL_LOG" to "Can read call history",
        "android.permission.RECORD_AUDIO" to "Can record microphone audio",
        "android.permission.CAMERA" to "Can access the camera",
        "android.permission.READ_CONTACTS" to "Can read your contacts list",
        "android.permission.ACCESS_FINE_LOCATION" to "Can track precise GPS location",
        "android.permission.READ_PHONE_STATE" to "Can read phone state and identifiers",
        "android.permission.PACKAGE_USAGE_STATS" to "Can monitor which apps you use",
        "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE" to "Can read all notifications including 2FA codes",
        "android.permission.MANAGE_EXTERNAL_STORAGE" to "Has broad access to files across shared storage"
    )

    fun audit(
        packageName: String,
        appName: String,
        versionName: String,
        apkPath: String,
        apkSizeBytes: Long,
        apkSha256: String,
        installerPackage: String?,
        isSystemApp: Boolean,
        isDebuggable: Boolean,
        targetSdk: Int,
        requestedPermissions: Set<String>,
        signatures: SignatureDatabase,
        strictSideloadWarnings: Boolean = true,
        nowMillis: Long = System.currentTimeMillis()
    ): AppRiskResult {
        val findings = mutableListOf<Finding>()
        val dangerous = requestedPermissions.filter { it in HIGH_RISK_PERMISSIONS }.sorted()
        val isSideloaded = !isSystemApp && installerPackage !in AppRiskResult.TRUSTED_INSTALLERS

        // 1. APK SHA-256 signature match
        val sigMatch = signatures.lookupSha256(apkSha256)
        if (sigMatch != null) {
            findings.add(
                Finding(
                    id = sigMatch.id,
                    title = "APK signature match: ${sigMatch.name}",
                    description = sigMatch.description,
                    severity = sigMatch.severity,
                    category = FindingCategory.SIGNATURE,
                    scoreImpact = 100
                )
            )
        }

        // 2. Sideloaded installer warning
        if (isSideloaded) {
            findings.add(
                Finding(
                    id = "app_sideloaded",
                    title = "Installed from outside official app store",
                    description = "Installer: ${installerPackage ?: "Unknown / Manual APK install"}. Sideloaded apps bypass store security checks.",
                    severity = if (strictSideloadWarnings) Severity.MEDIUM else Severity.LOW,
                    category = FindingCategory.INSTALLER,
                    scoreImpact = if (strictSideloadWarnings) 30 else 15
                )
            )
        }

        // 3. Debuggable release app check
        if (!isSystemApp && isDebuggable) {
            findings.add(
                Finding(
                    id = "app_debuggable",
                    title = "App is debuggable",
                    description = "Production apps should not ship with FLAG_DEBUGGABLE enabled. This is common in tampered or test builds.",
                    severity = Severity.MEDIUM,
                    category = FindingCategory.INSTALLER,
                    scoreImpact = 25
                )
            )
        }

        // 4. Toxic permission combinations
        val hasInternet = "android.permission.INTERNET" in requestedPermissions
        val hasSmsRead = "android.permission.READ_SMS" in requestedPermissions ||
            "android.permission.RECEIVE_SMS" in requestedPermissions
        val hasNotifListener = "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE" in requestedPermissions
        val hasOverlay = "android.permission.SYSTEM_ALERT_WINDOW" in requestedPermissions
        val hasAccessibility = "android.permission.BIND_ACCESSIBILITY_SERVICE" in requestedPermissions
        val hasInstallPkgs = "android.permission.REQUEST_INSTALL_PACKAGES" in requestedPermissions
        val hasCallLog = "android.permission.READ_CALL_LOG" in requestedPermissions
        val hasMic = "android.permission.RECORD_AUDIO" in requestedPermissions
        val hasLocation = "android.permission.ACCESS_FINE_LOCATION" in requestedPermissions

        if (hasSmsRead && hasInternet) {
            findings.add(
                Finding(
                    id = "combo_sms_stealer",
                    title = "OTP / SMS exfiltration risk",
                    description = "Requests both SMS reading/interception and internet access, a common banking/OTP stealer pattern.",
                    severity = if (isSideloaded) Severity.HIGH else Severity.MEDIUM,
                    category = FindingCategory.PERMISSION,
                    scoreImpact = if (isSideloaded) 55 else 30
                )
            )
        }

        if (hasNotifListener && hasInternet) {
            findings.add(
                Finding(
                    id = "combo_notif_otp",
                    title = "Notification interception risk",
                    description = "Can read all notifications (including 2FA codes and private chats) and transmit data online.",
                    severity = if (isSideloaded) Severity.HIGH else Severity.LOW,
                    category = FindingCategory.PERMISSION,
                    scoreImpact = if (isSideloaded) 45 else 20
                )
            )
        }

        if (hasAccessibility && hasOverlay) {
            findings.add(
                Finding(
                    id = "combo_overlay_trojan",
                    title = "Overlay + Accessibility trojan profile",
                    description = "Combining Accessibility control with screen overlays allows fake login prompts and automated taps.",
                    severity = Severity.HIGH,
                    category = FindingCategory.PERMISSION,
                    scoreImpact = 60
                )
            )
        }

        if (hasInstallPkgs && isSideloaded) {
            findings.add(
                Finding(
                    id = "combo_dropper",
                    title = "Potential dropper capability",
                    description = "Sideloaded app can request installation of additional unknown APKs.",
                    severity = Severity.HIGH,
                    category = FindingCategory.PERMISSION,
                    scoreImpact = 45
                )
            )
        }

        if (hasCallLog && hasMic && hasLocation && isSideloaded) {
            findings.add(
                Finding(
                    id = "combo_stalkerware",
                    title = "Spyware / stalkerware permission cluster",
                    description = "Sideloaded app requests call logs, microphone recording, and precise GPS location simultaneously.",
                    severity = Severity.HIGH,
                    category = FindingCategory.PERMISSION,
                    scoreImpact = 50
                )
            )
        }

        // 5. High count of dangerous permissions
        if (dangerous.size >= 6 && findings.none { it.severity == Severity.HIGH }) {
            findings.add(
                Finding(
                    id = "perm_excessive",
                    title = "Excessive sensitive permissions (${dangerous.size})",
                    description = "Requests many sensitive permissions; review whether all of them are needed for this app's purpose.",
                    severity = Severity.LOW,
                    category = FindingCategory.PERMISSION,
                    scoreImpact = 18
                )
            )
        }

        // 6. Outdated targetSdk
        if (!isSystemApp && targetSdk in 1..28) {
            findings.add(
                Finding(
                    id = "app_outdated_sdk",
                    title = "Outdated target Android API ($targetSdk)",
                    description = "Targets an older Android version, bypassing modern scoped storage and permission protections.",
                    severity = Severity.LOW,
                    category = FindingCategory.INSTALLER,
                    scoreImpact = 15
                )
            )
        }

        val totalScore = findings.sumOf { it.scoreImpact }.coerceIn(0, 100)
        val severity = when {
            sigMatch != null -> Severity.CRITICAL
            else -> Severity.fromScore(totalScore)
        }

        return AppRiskResult(
            packageName = packageName,
            appName = appName,
            versionName = versionName,
            apkPath = apkPath,
            apkSizeBytes = apkSizeBytes,
            apkSha256 = apkSha256,
            installerPackage = installerPackage,
            isSystemApp = isSystemApp,
            isDebuggable = isDebuggable,
            targetSdk = targetSdk,
            dangerousPermissions = dangerous,
            riskScore = totalScore,
            severity = severity,
            findings = findings.sortedByDescending { it.severity.rank },
            scannedAtMillis = nowMillis
        )
    }
}
