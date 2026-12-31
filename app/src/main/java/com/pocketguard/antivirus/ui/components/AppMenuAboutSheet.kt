package com.pocketguard.antivirus.ui.components

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketguard.antivirus.BuildConfig
import com.pocketguard.antivirus.model.DashboardTab
import com.pocketguard.antivirus.ui.PocketGuardUiState
import com.pocketguard.antivirus.ui.theme.PgColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppMenuAboutSheet(
    state: PocketGuardUiState,
    onDismiss: () -> Unit,
    onCheckAppUpdates: () -> Unit,
    onUpdateDefinitions: () -> Unit,
    onRunSelfTest: () -> Unit,
    onNavigate: (DashboardTab) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var copiedDiagnostics by remember { mutableStateOf(false) }

    val deviceModel = remember {
        val m = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() }
        val model = Build.MODEL.orEmpty()
        if (model.startsWith(m, ignoreCase = true)) model else "$m $model".trim()
    }
    val securityPatch = remember { Build.VERSION.SECURITY_PATCH.ifBlank { "Unknown" } }
    val intervalLabel = when (state.updateConfig.autoUpdateIntervalHours) {
        12 -> "Every 12h"
        24 -> "Daily"
        168 -> "Weekly"
        else -> "Every ${state.updateConfig.autoUpdateIntervalHours}h"
    }
    val autoSyncText = if (state.updateConfig.autoUpdateDefinitions) {
        "ON ($intervalLabel • ${if (state.updateConfig.autoUpdateWifiOnly) "Wi-Fi only" else "Any network"})"
    } else {
        "OFF (Manual)"
    }
    val maxFileSizeText = if (state.settings.isUnlimitedFileSize) {
        "Unlimited (∞)"
    } else {
        "${state.settings.maxFileSizeMb} MB"
    }
    val volumesText = if (state.memoryStats.storageVolumes.isEmpty()) {
        "None detected"
    } else {
        state.memoryStats.storageVolumes.joinToString(", ") { it.label }
    }
    val repoTrimmed = state.updateConfig.githubRepo.trim()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xF5081226),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 6.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Brand Hero Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PrismLogoMark(modifier = Modifier.size(56.dp))
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Prysm APK Guard",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = PgColors.TextPrimary
                    )
                    Text(
                        text = "On-Device APK & Storage Security",
                        style = MaterialTheme.typography.bodySmall,
                        color = PgColors.TextSecondary
                    )
                    Spacer(Modifier.height(5.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(text = "v${state.currentVersionName}", accent = PgColors.Sky)
                        StatusPill(text = "BUILD ${BuildConfig.VERSION_CODE}", accent = PgColors.Violet)
                    }
                }
            }

            // Quick App Menu
            GlassCard(cornerRadius = 22.dp, borderColor = PgColors.Sky.copy(alpha = 0.35f)) {
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    Text(
                        text = "APP MENU",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = PgColors.TextMuted,
                        letterSpacing = 1.2.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                    if (BuildConfig.ENABLE_SELF_UPDATE) {
                        MenuActionRow(
                            icon = Icons.Rounded.SystemUpdate,
                            accent = PgColors.Emerald,
                            title = "Check App Updates",
                            subtitle = "Check HTTPS release feed in Vault",
                            onClick = {
                                onDismiss()
                                onNavigate(DashboardTab.VAULT)
                                onCheckAppUpdates()
                            }
                        )
                        HorizontalDivider(color = Color.White.copy(alpha = 0.06f), modifier = Modifier.padding(horizontal = 16.dp))
                    }
                    MenuActionRow(
                        icon = Icons.Rounded.Sync,
                        accent = PgColors.Sky,
                        title = "Update Threat Definitions",
                        subtitle = "Current: ${state.signatureVersion} (${state.signatureCount} checks)",
                        onClick = {
                            onDismiss()
                            onUpdateDefinitions()
                        }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f), modifier = Modifier.padding(horizontal = 16.dp))
                    MenuActionRow(
                        icon = Icons.Rounded.BugReport,
                        accent = PgColors.Amber,
                        title = "Run EICAR Self-Test",
                        subtitle = "Safely verify the malware scanner engine",
                        onClick = {
                            onDismiss()
                            onRunSelfTest()
                        }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f), modifier = Modifier.padding(horizontal = 16.dp))
                    MenuActionRow(
                        icon = Icons.Rounded.Settings,
                        accent = PgColors.Violet,
                        title = "Prysm App Info & Permissions",
                        subtitle = "Open Android settings for this app",
                        onClick = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            runCatching { context.startActivity(intent) }
                        }
                    )
                    if (repoTrimmed.contains("/")) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.06f), modifier = Modifier.padding(horizontal = 16.dp))
                        MenuActionRow(
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            accent = PgColors.Sky,
                            title = "GitHub Repository",
                            subtitle = repoTrimmed,
                            onClick = {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://github.com/$repoTrimmed")
                                )
                                runCatching { context.startActivity(intent) }
                            }
                        )
                    }
                }
            }

            // About: Version & Engine Details
            GlassCard(cornerRadius = 22.dp, borderColor = PgColors.Violet.copy(alpha = 0.35f)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = PgColors.Violet, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "About & Version Details",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PgColors.TextPrimary
                        )
                    }
                    AboutDetailRow("App Name", "Prysm APK Guard")
                    AboutDetailRow("Version", "v${state.currentVersionName} (code ${BuildConfig.VERSION_CODE})")
                    AboutDetailRow("Package ID", context.packageName, monospace = true)
                    AboutDetailRow("Definitions", state.signatureVersion)
                    AboutDetailRow("Active Checks", "${state.signatureCount} rules & hashes")
                    AboutDetailRow(
                        "Last Defs Sync",
                        if (state.updateConfig.lastDefinitionsSyncMillis > 0L) {
                            formatTimestamp(state.updateConfig.lastDefinitionsSyncMillis)
                        } else {
                            "Built-in definitions"
                        }
                    )
                    AboutDetailRow("Auto-Update", autoSyncText)
                    AboutDetailRow("Max Scan Size", maxFileSizeText)
                    AboutDetailRow("Deep Archive", if (state.settings.deepArchiveInspection) "Enabled" else "Disabled")
                    AboutDetailRow("Quarantined", "${state.quarantineItems.size} file(s)")
                    AboutDetailRow("Scan Sessions", "${state.scanHistory.size} saved")
                }
            }

            // Device & Environment Details
            GlassCard(cornerRadius = 22.dp, borderColor = PgColors.Emerald.copy(alpha = 0.32f)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = PgColors.Emerald, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Device & Environment",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PgColors.TextPrimary
                        )
                    }
                    AboutDetailRow("Device", deviceModel)
                    AboutDetailRow("Android OS", "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                    AboutDetailRow("Security Patch", securityPatch)
                    AboutDetailRow(
                        "All Files Access",
                        if (state.hasDirectStorageAccess) "Granted" else "Not granted",
                        valueColor = if (state.hasDirectStorageAccess) PgColors.Emerald else PgColors.Amber
                    )
                    AboutDetailRow("Storage Volumes", volumesText)
                    AboutDetailRow(
                        "Memory (Free/Total)",
                        "${formatBytes(state.memoryStats.availableRamBytes)} / ${formatBytes(state.memoryStats.totalRamBytes)}"
                    )
                }
            }

            // Privacy & Engine Summary
            Surface(
                color = Color.White.copy(alpha = 0.045f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = PgColors.Emerald, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Privacy & Security Architecture",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PgColors.TextPrimary
                        )
                        Text(
                            text = "All file, APK, and link scans execute 100% locally on your phone with zero ads, trackers, or file uploads. Online updates use HTTPS-only with SHA-256 integrity checks. Respects Android sandbox rules without requiring root.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PgColors.TextSecondary
                        )
                    }
                }
            }

            // Copy Diagnostics button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (copiedDiagnostics) PgColors.EmeraldSoft else PgColors.SkySoft
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.28f),
                                (if (copiedDiagnostics) PgColors.Emerald else PgColors.Sky).copy(alpha = 0.65f)
                            )
                        ),
                        shape = RoundedCornerShape(999.dp)
                    )
                    .clickable {
                        val summary = buildString {
                            appendLine("Prysm APK Guard v${state.currentVersionName} (code ${BuildConfig.VERSION_CODE})")
                            appendLine("Package: ${context.packageName}")
                            appendLine("Definitions: ${state.signatureVersion} (${state.signatureCount} checks)")
                            appendLine("Auto-Update: $autoSyncText")
                            appendLine("Max File Size: $maxFileSizeText")
                            appendLine("Device: $deviceModel")
                            appendLine("OS: Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}), Patch $securityPatch")
                            appendLine("All Files Access: ${if (state.hasDirectStorageAccess) "Granted" else "Not granted"}")
                            appendLine("Volumes: $volumesText")
                        }
                        clipboard.setText(AnnotatedString(summary))
                        copiedDiagnostics = true
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (copiedDiagnostics) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = if (copiedDiagnostics) PgColors.Emerald else PgColors.Sky,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (copiedDiagnostics) "Diagnostics Copied" else "Copy App & Device Diagnostics",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (copiedDiagnostics) PgColors.Emerald else PgColors.Sky
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuActionRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.16f))
                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = PgColors.TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = PgColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = PgColors.TextMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun AboutDetailRow(
    label: String,
    value: String,
    monospace: Boolean = false,
    valueColor: Color = PgColors.TextPrimary
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = PgColors.TextMuted,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = if (monospace) FontFamily.Monospace else FontFamily.Default,
            fontWeight = FontWeight.Medium,
            color = valueColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
