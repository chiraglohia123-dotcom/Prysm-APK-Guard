package com.pocketguard.antivirus.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pocketguard.antivirus.model.AppRiskResult
import com.pocketguard.antivirus.model.DashboardTab
import com.pocketguard.antivirus.model.FileScanResult
import com.pocketguard.antivirus.ui.PocketGuardUiState
import com.pocketguard.antivirus.ui.components.AppMenuAboutSheet
import com.pocketguard.antivirus.ui.components.GlassCard
import com.pocketguard.antivirus.ui.components.GradientActionButton
import com.pocketguard.antivirus.ui.components.MiniTelemetryGauge
import com.pocketguard.antivirus.ui.components.PrismLogoMark
import com.pocketguard.antivirus.ui.components.PrismOrbGauge
import com.pocketguard.antivirus.ui.components.ScanProgressCard
import com.pocketguard.antivirus.ui.components.SeverityBadge
import com.pocketguard.antivirus.ui.components.StatusPill
import com.pocketguard.antivirus.ui.components.formatBytes
import com.pocketguard.antivirus.ui.components.formatTimestamp
import com.pocketguard.antivirus.ui.theme.PgColors

@Composable
fun ShieldScreen(
    state: PocketGuardUiState,
    onQuickRemoveClick: () -> Unit,
    onConfirmQuickRemove: (Set<String>, Set<String>, Boolean) -> Unit,
    onDismissQuickRemove: () -> Unit,
    onContinueUninstallQueue: () -> Unit,
    onSkipUninstallQueue: () -> Unit,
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
    onCheckAppUpdates: () -> Unit,
    onUpdateDefinitions: () -> Unit,
    onNavigate: (DashboardTab) -> Unit
) {
    val context = LocalContext.current
    var showAppMenu by remember { mutableStateOf(false) }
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
        state.progress.isScanning -> "Live progress & current file are shown in the scanner card below."
        totalThreats > 0 -> "Tap Quick Remove below to review and permanently remove threats."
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
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showAppMenu = true }
                        .padding(end = 8.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PrismLogoMark(modifier = Modifier.size(40.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Prysm",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = PgColors.TextPrimary
                            )
                            Spacer(Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Open App Menu & About",
                                tint = PgColors.Sky.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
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

        // Hero Aurora Glass Sphere Card — Main button switches to Quick Remove Threats when threats are found!
        item {
            val heroAccent = when {
                state.progress.isScanning -> PgColors.Sky
                totalThreats > 0 -> PgColors.Coral
                totalWarnings > 0 -> PgColors.Amber
                else -> PgColors.Emerald
            }
            GlassCard(
                borderColor = heroAccent.copy(alpha = 0.42f),
                cornerRadius = 28.dp,
                showHudCorners = false,
                cornerAccent = heroAccent
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(heroAccent.copy(alpha = 0.14f), Color.Transparent)
                            )
                        )
                        .padding(horizontal = 18.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PrismOrbGauge(
                        statusColor = statusColor,
                        isScanning = state.progress.isScanning,
                        icon = statusIcon,
                        progress = if (state.progress.isScanning) state.progress.fraction else null,
                        phaseLabel = state.progress.phase.ifBlank { "SCAN" },
                        onClick = {
                            if (!state.progress.isScanning) {
                                when {
                                    totalThreats > 0 || totalWarnings > 0 -> onQuickRemoveClick()
                                    else -> onScanAllStorage()
                                }
                            }
                        },
                        modifier = Modifier.size(198.dp)
                    )

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = when {
                            state.progress.isScanning -> "SCANNING ${state.progress.phase.ifBlank { "DEVICE" }.uppercase()}..."
                            totalThreats > 0 -> "TAP SHIELD TO REMOVE THREATS"
                            totalWarnings > 0 -> "TAP SHIELD FOR FILE & APP OPTIONS"
                            else -> "TAP SHIELD FOR FULL SCAN"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            state.progress.isScanning -> PgColors.Sky
                            totalThreats > 0 -> PgColors.Coral
                            totalWarnings > 0 -> PgColors.Amber
                            else -> PgColors.Emerald
                        },
                        letterSpacing = 1.2.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(18.dp))

                    // MAIN BUTTON: Quick Remove Threats when threats exist, otherwise Full Scan (Apps + Files)!
                    if (totalThreats > 0) {
                        GradientActionButton(
                            text = "Quick Remove Threats ($totalThreats)",
                            icon = Icons.Rounded.DeleteSweep,
                            enabled = !state.progress.isScanning,
                            brush = Brush.linearGradient(listOf(PgColors.Coral, PgColors.Amber)),
                            onClick = onQuickRemoveClick
                        )
                    } else {
                        GradientActionButton(
                            text = "Full Scan (Apps + Files)",
                            icon = Icons.Rounded.Radar,
                            enabled = !state.progress.isScanning,
                            brush = PgColors.PrismGradient,
                            onClick = onScanAllStorage
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Separate Internal Scan + SD Card Scan buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = if (state.hasDirectStorageAccess) onScanInternalStorage else onRequestStorageAccess,
                            enabled = !state.progress.isScanning,
                            border = BorderStroke(1.dp, PgColors.Emerald.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(999.dp),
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
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Icon(Icons.Rounded.SdStorage, contentDescription = null, tint = PgColors.Violet, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("SD Card Scan", color = PgColors.Violet, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                        }
                    }

                    // Keep Full Scan one tap away even when main CTA is Quick Remove
                    if (totalThreats > 0) {
                        Spacer(Modifier.height(8.dp))
                        TextButton(
                            onClick = onScanAllStorage,
                            enabled = !state.progress.isScanning
                        ) {
                            Icon(Icons.Rounded.Radar, contentDescription = null, tint = PgColors.Sky, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Run Full Scan (Apps + Files)", color = PgColors.Sky, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                        }
                    }

                    Spacer(Modifier.height(10.dp))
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

        // Remaining queued uninstalls banner
        if (state.pendingUninstallQueue.isNotEmpty()) {
            item {
                val nextApp = state.pendingUninstallQueue.first()
                GlassCard(borderColor = PgColors.Coral.copy(alpha = 0.55f), cornerRadius = 20.dp) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${state.pendingUninstallQueue.size} app(s) waiting to uninstall",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PgColors.Coral
                        )
                        Text(
                            text = "Next: ${nextApp.appName} (${nextApp.packageName})",
                            style = MaterialTheme.typography.bodySmall,
                            color = PgColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onContinueUninstallQueue,
                                colors = ButtonDefaults.buttonColors(containerColor = PgColors.Coral, contentColor = Color.White),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Continue Uninstall", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = onSkipUninstallQueue,
                                border = BorderStroke(1.dp, PgColors.Border),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text("Skip", color = PgColors.TextSecondary, fontSize = 12.sp)
                            }
                        }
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
                cornerRadius = 24.dp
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
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (state.isClearingCache) "Cleaning..." else "Clear Cache", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        if (com.pocketguard.antivirus.BuildConfig.ENABLE_TASK_KILLER) {
                            Button(
                                onClick = onCleanRam,
                                enabled = !state.isCleaningRam,
                                colors = ButtonDefaults.buttonColors(containerColor = PgColors.Violet, contentColor = Color.White),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (state.isCleaningRam) "Freeing..." else "Clean RAM", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        } else {
                            Button(
                                onClick = {
                                    runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS)) }
                                        .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)) } }
                                        .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) } }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PgColors.Violet, contentColor = Color.White),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Manage Apps", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }

                    state.lastRamCleanup?.let { res ->
                        val noteColor = if (res.restrictedByOs) PgColors.Amber else PgColors.Sky
                        Surface(
                            color = if (res.restrictedByOs) PgColors.AmberSoft else PgColors.SkySoft,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, noteColor.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (res.restrictedByOs) {
                                        val osLabel = res.androidReleaseLabel.ifBlank { "14+" }
                                        "Android $osLabel blocks killing other apps' RAM. Reclaimed ${formatBytes(res.ownHeapFreedBytes)} from Prysm (free RAM: ${formatBytes(res.ramBeforeBytes)} → ${formatBytes(res.ramAfterBytes)})."
                                    } else {
                                        "Signalled ${res.appsStoppedCount} app(s) • Free RAM: ${formatBytes(res.ramBeforeBytes)} → ${formatBytes(res.ramAfterBytes)} (+${formatBytes(res.reclaimedBytes)})."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = noteColor
                                )
                                if (res.restrictedByOs) {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS)) }
                                                .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)) } }
                                                .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) } }
                                        },
                                        border = BorderStroke(1.dp, PgColors.Violet.copy(alpha = 0.55f)),
                                        shape = RoundedCornerShape(999.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Open Manage Apps (Force Stop)",
                                            color = PgColors.Violet,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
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
                Text("Command Deck", style = MaterialTheme.typography.titleMedium, color = PgColors.TextPrimary)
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
                GlassCard(borderColor = PgColors.Sky.copy(alpha = 0.45f), cornerRadius = 22.dp) {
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
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text("Allow", color = PgColors.Sky, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            GlassCard(cornerRadius = 22.dp) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = PgColors.Sky, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("On-Device Privacy & Android Sandbox", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = PgColors.TextPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "All scans run locally. Clear Cache cleans Prysm + shared thumbnail/temp files; Clean RAM stops background apps on Android 8–13, and on Android 14+ reclaims Prysm's heap with a Force Stop shortcut. Defs v${state.signatureVersion}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PgColors.TextSecondary
                        )
                    }
                }
            }
        }
    }

    // Confirmation dialog BEFORE removing any malicious or flagged files/apps permanently!
    if (state.showQuickRemoveDialog) {
        val displayFiles = if (state.threatFiles.isNotEmpty()) {
            state.threatFiles
        } else {
            state.fileResults.filter { it.isSuspicious && !it.quarantined }.take(15)
        }
        val displayApps = if (state.threatApps.isNotEmpty()) {
            state.threatApps
        } else {
            state.appResults.filter { it.riskScore in 15..59 }.take(15)
        }
        val isThreatMode = state.threatFiles.isNotEmpty() || state.threatApps.isNotEmpty()
        QuickRemoveThreatsDialog(
            threatFiles = displayFiles,
            threatApps = displayApps,
            preselectItems = isThreatMode,
            isThreatMode = isThreatMode,
            onDismiss = onDismissQuickRemove,
            onOpenFiles = {
                onDismissQuickRemove()
                onNavigate(DashboardTab.FILES)
            },
            onOpenApps = {
                onDismissQuickRemove()
                onNavigate(DashboardTab.APPS)
            },
            onConfirmRemove = { fileIds, appPkgs ->
                onConfirmQuickRemove(fileIds, appPkgs, false)
            },
            onQuarantineFilesOnly = { fileIds ->
                onConfirmQuickRemove(fileIds, emptySet(), true)
            }
        )
    }

    if (showAppMenu) {
        AppMenuAboutSheet(
            state = state,
            onDismiss = { showAppMenu = false },
            onCheckAppUpdates = onCheckAppUpdates,
            onUpdateDefinitions = onUpdateDefinitions,
            onRunSelfTest = onRunSelfTest,
            onNavigate = onNavigate
        )
    }
}

@Composable
private fun QuickRemoveThreatsDialog(
    threatFiles: List<FileScanResult>,
    threatApps: List<AppRiskResult>,
    preselectItems: Boolean,
    isThreatMode: Boolean,
    onDismiss: () -> Unit,
    onOpenFiles: () -> Unit,
    onOpenApps: () -> Unit,
    onConfirmRemove: (Set<String>, Set<String>) -> Unit,
    onQuarantineFilesOnly: (Set<String>) -> Unit
) {
    var selectedFileIds by remember(threatFiles, preselectItems) {
        mutableStateOf(if (preselectItems) threatFiles.map { it.id }.toSet() else emptySet())
    }
    var selectedAppPkgs by remember(threatApps, preselectItems) {
        mutableStateOf(
            if (preselectItems) threatApps.filterNot { it.isSystemApp }.map { it.packageName }.toSet()
            else emptySet()
        )
    }
    val totalSelected = selectedFileIds.size + selectedAppPkgs.size

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0D172B),
        shape = RoundedCornerShape(26.dp),
        icon = {
            Icon(
                imageVector = Icons.Rounded.DeleteForever,
                contentDescription = null,
                tint = if (isThreatMode) PgColors.Coral else PgColors.Amber,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = if (isThreatMode) "Remove Threats Permanently?" else "File & App Remove Options",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = PgColors.TextPrimary,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenFiles,
                        border = BorderStroke(1.dp, PgColors.Sky.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text("Open Files", color = PgColors.Sky, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onOpenApps,
                        border = BorderStroke(1.dp, PgColors.Violet.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text("Open Apps", color = PgColors.Violet, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    text = if (isThreatMode) {
                        "Please review and confirm each item before permanent removal. Uninstalling flagged apps opens Android's system confirmation prompt one by one."
                    } else {
                        "No critical threats found. Showing top flagged warnings (unchecked by default) — select any file or app to remove or open the full tab above."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = PgColors.TextSecondary
                )

                if (threatApps.isNotEmpty()) {
                    Text(
                        text = "Flagged Apps (${threatApps.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = PgColors.Coral,
                        fontWeight = FontWeight.Bold
                    )
                    threatApps.forEach { app ->
                        val isSelected = app.packageName in selectedAppPkgs
                        val canUninstall = !app.isSystemApp
                        Surface(
                            color = PgColors.BackgroundAlt,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, PgColors.forSeverity(app.severity).copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = canUninstall) {
                                    selectedAppPkgs = if (isSelected) selectedAppPkgs - app.packageName else selectedAppPkgs + app.packageName
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    enabled = canUninstall,
                                    onCheckedChange = { checked ->
                                        selectedAppPkgs = if (checked) selectedAppPkgs + app.packageName else selectedAppPkgs - app.packageName
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = PgColors.Coral)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.appName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = PgColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = if (canUninstall) (app.findings.firstOrNull()?.title ?: app.packageName) else "System app (disable in Settings)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PgColors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                SeverityBadge(app.severity)
                            }
                        }
                    }
                }

                if (threatFiles.isNotEmpty()) {
                    Text(
                        text = "Flagged Files (${threatFiles.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = PgColors.Amber,
                        fontWeight = FontWeight.Bold
                    )
                    threatFiles.forEach { file ->
                        val isSelected = file.id in selectedFileIds
                        Surface(
                            color = PgColors.BackgroundAlt,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, PgColors.forSeverity(file.severity).copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedFileIds = if (isSelected) selectedFileIds - file.id else selectedFileIds + file.id
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { checked ->
                                        selectedFileIds = if (checked) selectedFileIds + file.id else selectedFileIds - file.id
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = PgColors.Coral)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(file.fileName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = PgColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = file.findings.firstOrNull()?.title ?: formatBytes(file.sizeBytes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PgColors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                SeverityBadge(file.severity)
                            }
                        }
                    }
                }

                if (selectedFileIds.isNotEmpty()) {
                    TextButton(
                        onClick = { onQuarantineFilesOnly(selectedFileIds) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = PgColors.Amber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Move selected files to Quarantine instead", color = PgColors.Amber, fontSize = 12.sp)
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = PgColors.TextSecondary)
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmRemove(selectedFileIds, selectedAppPkgs) },
                enabled = totalSelected > 0,
                colors = ButtonDefaults.buttonColors(containerColor = PgColors.Coral, contentColor = Color.White),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text("Remove ($totalSelected)", fontWeight = FontWeight.Bold)
            }
        }
    )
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
    GlassCard(modifier = modifier.clickable(onClick = onClick), borderColor = accent.copy(alpha = 0.28f), cornerRadius = 22.dp) {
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
    GlassCard(modifier = modifier.clickable(enabled = enabled, onClick = onClick), cornerRadius = 22.dp) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        Brush.linearGradient(if (enabled) gradient else listOf(PgColors.SurfaceElevated, PgColors.SurfaceElevated)),
                        RoundedCornerShape(14.dp)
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
