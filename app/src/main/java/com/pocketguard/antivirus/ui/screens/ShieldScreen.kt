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
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.pocketguard.antivirus.ui.components.MiniTelemetryGauge
import com.pocketguard.antivirus.ui.components.PrismLogoMark
import com.pocketguard.antivirus.ui.components.PrismOrbGauge
import com.pocketguard.antivirus.ui.components.ScanProgressCard
import com.pocketguard.antivirus.ui.components.StatusPill
import com.pocketguard.antivirus.ui.components.formatBytes
import com.pocketguard.antivirus.ui.components.formatTimestamp
import com.pocketguard.antivirus.ui.theme.PgColors

@Composable
fun ShieldScreen(
    state: PocketGuardUiState,
    onScanAllStorage: () -> Unit,
    onScanInternalStorage: () -> Unit,
    onScanSdCard: () -> Unit,
    onScanDownloads: () -> Unit,
    onPickFile: () -> Unit,
    onPickFolder: () -> Unit,
    onScanApps: () -> Unit,
    onRunSelfTest: () -> Unit,
    onClearCache: () -> Unit,
    onCleanRam: () -> Unit,
    onRequestStorageAccess: () -> Unit,
    onCancelScan: () -> Unit,
    onNavigate: (DashboardTab) -> Unit
) {
    val totalThreats = state.activeFileThreats + state.highRiskApps
    val totalWarnings = state.activeFileSuspicious + state.suspiciousApps
    val mem = state.memoryStats
    val sdCount = mem.storageVolumes.count { it.isRemovable }

    val statusColor = when {
        totalThreats > 0 -> PgColors.Coral
        totalWarnings > 0 -> PgColors.Amber
        else -> PgColors.Emerald
    }
    val statusTitle = when {
        state.progress.isScanning -> "Scanning Device..."
        totalThreats > 0 -> "$totalThreats Threat(s) Found"
        totalWarnings > 0 -> "$totalWarnings Warning(s) Active"
        state.lastScanMillis == null -> "Shield Online"
        else -> "System Protected"
    }
    val statusSubtitle = when {
        state.progress.isScanning -> state.progress.currentItem
        totalThreats > 0 -> "Open Files or Apps to quarantine or remove threats."
        totalWarnings > 0 -> "Review heuristic warnings or sideloaded installers."
        state.lastScanMillis == null -> {
            if (sdCount > 0) "Internal + $sdCount SD card detected."
            else "Internal storage ready. Insert or pick an SD card anytime."
        }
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
        // Futuristic Header with holographic logo
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PrismLogoMark(modifier = Modifier.size(40.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Prysm",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = PgColors.TextPrimary
                        )
                        Text(
                            text = "APK GUARD • v${state.currentVersionName}",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = PgColors.Sky,
                            letterSpacing = 1.4.sp
                        )
                    }
                }
                StatusPill(
                    text = enginePillText,
                    accent = if (totalThreats > 0) PgColors.Coral else PgColors.Emerald
                )
            }
        }

        // Hero Cyber-HUD Radar Scanner Card with 3 SEPARATE Scan Buttons
        item {
            GlassCard(
                borderColor = statusColor.copy(alpha = 0.50f),
                cornerRadius = 26.dp,
                showHudCorners = true,
                cornerAccent = if (totalThreats > 0) PgColors.Coral else PgColors.Sky
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(statusColor.copy(alpha = 0.14f), Color.Transparent)
                            )
                        )
                        .padding(horizontal = 18.dp, vertical = 22.dp),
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

                    // 1. Dedicated Full Scan button (Internal + SD Card)
                    GradientActionButton(
                        text = if (state.hasDirectStorageAccess) "Full Scan (Internal + SD)" else "Enable Full Scan Access",
                        icon = Icons.Rounded.Radar,
                        enabled = !state.progress.isScanning,
                        brush = if (totalThreats > 0) {
                            Brush.linearGradient(listOf(PgColors.Coral, PgColors.Amber))
                        } else {
                            PgColors.PrismGradient
                        },
                        onClick = if (state.hasDirectStorageAccess) onScanAllStorage else onRequestStorageAccess
                    )

                    Spacer(Modifier.height(10.dp))

                    // 2. Separate Internal Scan + 3. Separate SD Card Scan buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = if (state.hasDirectStorageAccess) onScanInternalStorage else onRequestStorageAccess,
                            enabled = !state.progress.isScanning,
                            border = BorderStroke(1.dp, PgColors.Emerald.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = PgColors.Emerald, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Internal Scan", color = PgColors.Emerald, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onScanSdCard,
                            enabled = !state.progress.isScanning,
                            border = BorderStroke(1.dp, PgColors.Violet.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Icon(Icons.Rounded.SdStorage, contentDescription = null, tint = PgColors.Violet, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("SD Card Scan", color = PgColors.Violet, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        HeroMetaChip(label = "VOLUMES", value = "${mem.storageVolumes.size}")
                        HeroMetaChip(label = "CHECKS", value = "${state.signatureCount}")
                        HeroMetaChip(
                            label = "POSTURE",
                            value = state.securityReport?.let { "${it.score}/100" } ?: "—"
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

        // Live Telemetry Strip with SEPARATE Clear Cache + Clean RAM buttons
        item {
            GlassCard(
                borderColor = PgColors.Violet.copy(alpha = 0.35f),
                cornerRadius = 20.dp
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MiniTelemetryGauge(
                            fraction = mem.usedRamFraction,
                            valueText = "${(mem.usedRamFraction * 100).toInt()}%",
                            label = "RAM Used",
                            accent = if (mem.usedRamFraction > 0.85f) PgColors.Coral else PgColors.Violet,
                            sizeDp = 64.dp
                        )
                        MiniTelemetryGauge(
                            fraction = mem.usedStorageFraction,
                            valueText = "${(mem.usedStorageFraction * 100).toInt()}%",
                            label = "Storage",
                            accent = PgColors.Emerald,
                            sizeDp = 64.dp
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = formatBytes(mem.totalCleanableCacheBytes),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = PgColors.Sky
                            )
                            Text(
                                text = "CLEANABLE",
                                style = MaterialTheme.typography.labelSmall,
                                color = PgColors.TextSecondary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onClearCache,
                            enabled = !state.isClearingCache,
                            colors = ButtonDefaults.buttonColors(containerColor = PgColors.Sky, contentColor = Color(0xFF021D29)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (state.isClearingCache) "Cleaning..." else "Clear Cache", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Button(
                            onClick = onCleanRam,
                            enabled = !state.isCleaningRam,
                            colors = ButtonDefaults.buttonColors(containerColor = PgColors.Violet, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (state.isCleaningRam) "Freeing..." else "Clean RAM", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Threat counters bento strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "Threats",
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
                    label = "Vault",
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
                    text = "Command Deck",
                    style = MaterialTheme.typography.titleMedium,
                    color = PgColors.TextPrimary
                )
                if (state.updateConfig.autoUpdateDefinitions) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Sync, contentDescription = null, tint = PgColors.Emerald, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Auto-defs ON", style = MaterialTheme.typography.labelSmall, color = PgColors.Emerald)
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickActionCard(
                        icon = Icons.Rounded.Download,
                        title = "Downloads",
                        subtitle = "Fast folder scan",
                        gradient = listOf(PgColors.Emerald, PgColors.Sky),
                        enabled = !state.progress.isScanning && state.hasDirectStorageAccess,
                        modifier = Modifier.weight(1f),
                        onClick = onScanDownloads
                    )
                    QuickActionCard(
                        icon = Icons.AutoMirrored.Rounded.InsertDriveFile,
                        title = "Single File",
                        subtitle = "APK, PDF, ZIP, scripts",
                        gradient = listOf(PgColors.Sky, Color(0xFF3B82F6)),
                        enabled = !state.progress.isScanning,
                        modifier = Modifier.weight(1f),
                        onClick = onPickFile
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickActionCard(
                        icon = Icons.Rounded.FolderOpen,
                        title = "Pick Folder",
                        subtitle = "Private SAF scan",
                        gradient = listOf(PgColors.Violet, PgColors.Sky),
                        enabled = !state.progress.isScanning,
                        modifier = Modifier.weight(1f),
                        onClick = onPickFolder
                    )
                    QuickActionCard(
                        icon = Icons.Rounded.Apps,
                        title = "Audit Apps",
                        subtitle = "APK hash & perms",
                        gradient = listOf(PgColors.Amber, Color(0xFFF97316)),
                        enabled = !state.progress.isScanning,
                        modifier = Modifier.weight(1f),
                        onClick = onScanApps
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickActionCard(
                        icon = Icons.Rounded.Security,
                        title = "Tools & Link",
                        subtitle = "Audit, junk, URL",
                        gradient = listOf(PgColors.Sky, PgColors.Violet),
                        enabled = true,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(DashboardTab.TOOLS) }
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

        if (!state.hasDirectStorageAccess) {
            item {
                GlassCard(borderColor = PgColors.Sky.copy(alpha = 0.45f), cornerRadius = 18.dp) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.SdStorage, contentDescription = null, tint = PgColors.Sky, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Grant All Files Access", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = PgColors.TextPrimary)
                            Text("Unlocks Full, Internal, SD Card scans & shared cache cleanup.", style = MaterialTheme.typography.bodySmall, color = PgColors.TextSecondary)
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = onRequestStorageAccess,
                            border = BorderStroke(1.dp, PgColors.Sky.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Allow", color = PgColors.Sky, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            GlassCard(cornerRadius = 18.dp) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = PgColors.Sky, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("On-Device Privacy & Android Sandbox", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = PgColors.TextPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "All scans run locally. Clear Cache cleans Prysm + shared thumbnail/temp files; Clean RAM stops cached background user apps. Defs v${state.signatureVersion}.",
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
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = PgColors.TextPrimary)
        Text(label, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = PgColors.TextMuted, letterSpacing = 0.8.sp)
    }
}

@Composable
private fun MetricTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    GlassCard(modifier = modifier.clickable(onClick = onClick), borderColor = accent.copy(alpha = 0.28f), cornerRadius = 18.dp) {
        Column(modifier = Modifier.padding(vertical = 13.dp, horizontal = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(6.dp).background(accent, CircleShape))
                Spacer(Modifier.width(6.dp))
                Text(label, style = MaterialTheme.typography.labelSmall, color = PgColors.TextSecondary, maxLines = 1)
            }
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, color = accent)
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
    GlassCard(modifier = modifier.clickable(enabled = enabled, onClick = onClick), cornerRadius = 18.dp) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        Brush.linearGradient(if (enabled) gradient else listOf(PgColors.SurfaceElevated, PgColors.SurfaceElevated)),
                        RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = if (enabled) Color(0xFF03111E) else PgColors.TextMuted, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = if (enabled) PgColors.TextPrimary else PgColors.TextMuted)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = PgColors.TextSecondary)
        }
    }
}
