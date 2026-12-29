package com.pocketguard.antivirus.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketguard.antivirus.model.DashboardTab
import com.pocketguard.antivirus.ui.PocketGuardUiState
import com.pocketguard.antivirus.ui.components.GlassCard
import com.pocketguard.antivirus.ui.components.GradientActionButton
import com.pocketguard.antivirus.ui.components.PrismLogoMark
import com.pocketguard.antivirus.ui.components.PrismOrbGauge
import com.pocketguard.antivirus.ui.components.ScanProgressCard
import com.pocketguard.antivirus.ui.components.StatusPill
import com.pocketguard.antivirus.ui.components.formatTimestamp
import com.pocketguard.antivirus.ui.theme.PgColors

@Composable
fun ShieldScreen(
    state: PocketGuardUiState,
    onScanDownloads: () -> Unit,
    onPickFile: () -> Unit,
    onPickFolder: () -> Unit,
    onScanApps: () -> Unit,
    onRunSelfTest: () -> Unit,
    onRequestStorageAccess: () -> Unit,
    onCancelScan: () -> Unit,
    onNavigate: (DashboardTab) -> Unit
) {
    val totalThreats = state.activeFileThreats + state.highRiskApps
    val totalWarnings = state.activeFileSuspicious + state.suspiciousApps

    val statusColor = when {
        totalThreats > 0 -> PgColors.Coral
        totalWarnings > 0 -> PgColors.Amber
        else -> PgColors.Emerald
    }
    val statusTitle = when {
        state.progress.isScanning -> "Scanning Device..."
        totalThreats > 0 -> "$totalThreats Threat(s) Detected"
        totalWarnings > 0 -> "Review $totalWarnings Warning(s)"
        state.lastScanMillis == null -> "Shield Ready"
        else -> "All Clear"
    }
    val statusSubtitle = when {
        state.progress.isScanning -> state.progress.currentItem
        totalThreats > 0 -> "Open Files or Apps to quarantine or remove flagged items."
        totalWarnings > 0 -> "Suspicious heuristics or sideloaded items need a quick look."
        state.lastScanMillis == null -> "Inspect downloads, APKs, and installed apps directly on-device."
        else -> "Last scan: ${formatTimestamp(state.lastScanMillis)}"
    }
    val statusIcon = when {
        totalThreats > 0 -> Icons.Rounded.GppBad
        totalWarnings > 0 -> Icons.Rounded.GppMaybe
        else -> Icons.Rounded.VerifiedUser
    }

    val enginePillText = when {
        state.updateConfig.autoUpdateDefinitions && state.signatureVersion.contains("online") -> "AUTO SYNC"
        state.signatureVersion.contains("online") -> "ONLINE DEFS"
        state.updateConfig.autoUpdateDefinitions -> "AUTO READY"
        else -> "OFFLINE"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Modern header with custom geometric Prism logo mark
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PrismLogoMark(modifier = Modifier.size(34.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Prysm",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = PgColors.TextPrimary
                        )
                        Text(
                            text = "APK GUARD",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = PgColors.Sky,
                            letterSpacing = 1.6.sp
                        )
                    }
                }
                StatusPill(
                    text = enginePillText,
                    accent = if (totalThreats > 0) PgColors.Coral else PgColors.Emerald
                )
            }
        }

        // Hero Prism Radar card
        item {
            GlassCard(
                borderColor = statusColor.copy(alpha = 0.45f),
                cornerRadius = 26.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(statusColor.copy(alpha = 0.14f), Color.Transparent)
                            )
                        )
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PrismOrbGauge(
                        statusColor = statusColor,
                        isScanning = state.progress.isScanning,
                        icon = statusIcon,
                        modifier = Modifier.size(164.dp)
                    )

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = statusTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = PgColors.TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = statusSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = PgColors.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(18.dp))

                    GradientActionButton(
                        text = if (state.hasDirectStorageAccess) "Scan Downloads Folder" else "Select Folder to Scan",
                        icon = if (state.hasDirectStorageAccess) Icons.Rounded.Download else Icons.Rounded.FolderOpen,
                        enabled = !state.progress.isScanning,
                        brush = if (totalThreats > 0) {
                            Brush.linearGradient(listOf(PgColors.Coral, PgColors.Amber))
                        } else {
                            PgColors.PrismGradient
                        },
                        onClick = if (state.hasDirectStorageAccess) onScanDownloads else onPickFolder
                    )

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        HeroMetaChip(label = "CHECKS", value = "${state.signatureCount}")
                        HeroMetaChip(label = "VERSION", value = "v${state.currentVersionName}")
                        HeroMetaChip(
                            label = "SYNC",
                            value = if (state.updateConfig.autoUpdateDefinitions) "${state.updateConfig.autoUpdateIntervalHours}h" else "Manual"
                        )
                    }
                }
            }
        }

        if (state.progress.isScanning) {
            item {
                ScanProgressCard(
                    progress = state.progress,
                    onCancel = onCancelScan
                )
            }
        }

        if (!state.hasDirectStorageAccess) {
            item {
                GlassCard(
                    borderColor = PgColors.Sky.copy(alpha = 0.4f),
                    cornerRadius = 18.dp
                ) {
                    Column(
                        modifier = Modifier
                            .background(PgColors.SkySoft.copy(alpha = 0.45f))
                            .padding(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = PgColors.Sky, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Optional: Direct Downloads Access",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = PgColors.TextPrimary
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Scan any file or folder privately with Android's picker anytime. Enable storage access only if you want one-tap Downloads scanning and Quarantine moves.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PgColors.TextSecondary
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onRequestStorageAccess,
                            border = BorderStroke(1.dp, PgColors.Sky.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Enable Direct Access", color = PgColors.Sky, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Bento metric tiles
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "File Threats",
                    value = state.activeFileThreats.toString(),
                    accent = if (state.activeFileThreats > 0) PgColors.Coral else PgColors.Emerald,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(DashboardTab.FILES) }
                )
                MetricTile(
                    label = "Risky Apps",
                    value = state.highRiskApps.toString(),
                    accent = if (state.highRiskApps > 0) PgColors.Coral else PgColors.Sky,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(DashboardTab.APPS) }
                )
                MetricTile(
                    label = "Vault Items",
                    value = state.quarantineItems.size.toString(),
                    accent = if (state.quarantineItems.isNotEmpty()) PgColors.Amber else PgColors.Violet,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(DashboardTab.VAULT) }
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Quick Scanners",
                    style = MaterialTheme.typography.titleMedium,
                    color = PgColors.TextPrimary
                )
                if (state.updateConfig.autoUpdateDefinitions) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, tint = PgColors.Emerald, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Auto-defs ON",
                            style = MaterialTheme.typography.labelSmall,
                            color = PgColors.Emerald
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickActionCard(
                        icon = Icons.AutoMirrored.Rounded.InsertDriveFile,
                        title = "Scan File",
                        subtitle = "APK, PDF, ZIP, scripts",
                        gradient = listOf(PgColors.Sky, Color(0xFF2563EB)),
                        enabled = !state.progress.isScanning,
                        modifier = Modifier.weight(1f),
                        onClick = onPickFile
                    )
                    QuickActionCard(
                        icon = Icons.Rounded.FolderOpen,
                        title = "Scan Folder",
                        subtitle = "Recursive SAF scan",
                        gradient = listOf(PgColors.Emerald, Color(0xFF0EA5E9)),
                        enabled = !state.progress.isScanning,
                        modifier = Modifier.weight(1f),
                        onClick = onPickFolder
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickActionCard(
                        icon = Icons.Rounded.Apps,
                        title = "Audit Apps",
                        subtitle = "APK hash & permissions",
                        gradient = listOf(PgColors.Amber, Color(0xFFF97316)),
                        enabled = !state.progress.isScanning,
                        modifier = Modifier.weight(1f),
                        onClick = onScanApps
                    )
                    QuickActionCard(
                        icon = Icons.Rounded.BugReport,
                        title = "Self-Test",
                        subtitle = "Safe EICAR check",
                        gradient = listOf(PgColors.Coral, PgColors.Violet),
                        enabled = !state.progress.isScanning,
                        modifier = Modifier.weight(1f),
                        onClick = onRunSelfTest
                    )
                }
            }
        }

        item {
            GlassCard(cornerRadius = 18.dp) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = PgColors.Sky,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "On-Device Privacy & Android Limits",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PgColors.TextPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "All scanning runs 100% locally on your phone — no files are uploaded. Prysm APK Guard inspects downloads, APKs, permissions, and archives without root. Definitions v${state.signatureVersion} (${state.signatureCount} checks).",
                            style = MaterialTheme.typography.bodySmall,
                            color = PgColors.TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMetaChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = PgColors.TextPrimary
        )
        Text(
            text = label,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = PgColors.TextMuted,
            letterSpacing = 0.8.sp
        )
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = modifier.clickable(onClick = onClick),
        borderColor = accent.copy(alpha = 0.25f),
        cornerRadius = 18.dp
    ) {
        Column(modifier = Modifier.padding(vertical = 14.dp, horizontal = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(accent, CircleShape)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = PgColors.TextSecondary,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = accent
            )
        }
    }
}

@Composable
private fun QuickActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    gradient: List<Color>,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = modifier.clickable(enabled = enabled, onClick = onClick),
        cornerRadius = 18.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        Brush.linearGradient(gradient),
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Color(0xFF04111F), modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (enabled) PgColors.TextPrimary else PgColors.TextMuted
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = PgColors.TextSecondary
            )
        }
    }
}
