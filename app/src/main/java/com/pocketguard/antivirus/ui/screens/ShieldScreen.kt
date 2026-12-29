package com.pocketguard.antivirus.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pocketguard.antivirus.model.DashboardTab
import com.pocketguard.antivirus.ui.PocketGuardUiState
import com.pocketguard.antivirus.ui.components.ScanProgressCard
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
        state.lastScanMillis == null -> "Ready to Scan"
        else -> "No Threats Found"
    }
    val statusSubtitle = when {
        state.progress.isScanning -> state.progress.currentItem
        totalThreats > 0 -> "Open Files or Apps to quarantine or remove flagged items."
        totalWarnings > 0 -> "Suspicious heuristics or sideloaded items need a quick look."
        state.lastScanMillis == null -> "Run a Downloads scan or pick any file to inspect it offline."
        else -> "Last scan: ${formatTimestamp(state.lastScanMillis)}"
    }
    val statusIcon = when {
        totalThreats > 0 -> Icons.Rounded.GppBad
        totalWarnings > 0 -> Icons.Rounded.GppMaybe
        else -> Icons.Rounded.VerifiedUser
    }

    val pulseTransition = rememberInfiniteTransition(label = "shieldPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (state.progress.isScanning) 1.12f else 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (state.progress.isScanning) 900 else 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PgColors.Background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = PgColors.Emerald,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Prysm APK Guard",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = PgColors.TextPrimary
                    )
                }
                Surface(
                    color = PgColors.SurfaceElevated,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, PgColors.Border)
                ) {
                    Text(
                        text = if (state.signatureVersion.contains("online")) "ONLINE DEFS" else "OFFLINE ENGINE",
                        style = MaterialTheme.typography.labelSmall,
                        color = PgColors.Emerald,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
                colors = CardDefaults.cardColors(containerColor = PgColors.Surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(statusColor.copy(alpha = 0.14f), Color.Transparent)
                            )
                        )
                        .padding(vertical = 26.dp, horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(116.dp)
                                .scale(pulseScale)
                                .background(statusColor.copy(alpha = 0.14f), CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .size(84.dp)
                                .background(statusColor.copy(alpha = 0.22f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(46.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = statusTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = PgColors.TextPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = statusSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PgColors.TextSecondary
                    )
                    Spacer(Modifier.height(20.dp))

                    Button(
                        onClick = if (state.hasDirectStorageAccess) onScanDownloads else onPickFolder,
                        enabled = !state.progress.isScanning,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PgColors.Emerald,
                            contentColor = Color(0xFF032319)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(
                            imageVector = if (state.hasDirectStorageAccess) Icons.Rounded.Download else Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (state.hasDirectStorageAccess) "Scan Downloads Folder" else "Select Folder to Scan",
                            fontWeight = FontWeight.Bold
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
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PgColors.SkySoft.copy(alpha = 0.7f)),
                    border = BorderStroke(1.dp, PgColors.Sky.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = PgColors.Sky, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Optional: Direct Downloads Access",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = PgColors.TextPrimary
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "You can always scan any file or folder with Android's private picker. Grant storage access only if you want one-tap Downloads scanning and Quarantine moves.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PgColors.TextSecondary
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onRequestStorageAccess,
                            border = BorderStroke(1.dp, PgColors.Sky.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Enable Direct Access", color = PgColors.Sky, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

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
                    label = "High-Risk Apps",
                    value = state.highRiskApps.toString(),
                    accent = if (state.highRiskApps > 0) PgColors.Coral else PgColors.Sky,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(DashboardTab.APPS) }
                )
                MetricTile(
                    label = "Quarantined",
                    value = state.quarantineItems.size.toString(),
                    accent = if (state.quarantineItems.isNotEmpty()) PgColors.Amber else PgColors.TextSecondary,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(DashboardTab.VAULT) }
                )
            }
        }

        item {
            Text(
                text = "Quick Scanners",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = PgColors.TextPrimary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickActionCard(
                        icon = Icons.AutoMirrored.Rounded.InsertDriveFile,
                        title = "Scan Single File",
                        subtitle = "APK, PDF, ZIP, scripts",
                        accent = PgColors.Sky,
                        enabled = !state.progress.isScanning,
                        modifier = Modifier.weight(1f),
                        onClick = onPickFile
                    )
                    QuickActionCard(
                        icon = Icons.Rounded.FolderOpen,
                        title = "Scan Folder",
                        subtitle = "Recursive SAF scan",
                        accent = PgColors.Emerald,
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
                        accent = PgColors.Amber,
                        enabled = !state.progress.isScanning,
                        modifier = Modifier.weight(1f),
                        onClick = onScanApps
                    )
                    QuickActionCard(
                        icon = Icons.Rounded.BugReport,
                        title = "Run Self-Test",
                        subtitle = "Safe EICAR verification",
                        accent = PgColors.Coral,
                        enabled = !state.progress.isScanning,
                        modifier = Modifier.weight(1f),
                        onClick = onRunSelfTest
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PgColors.Surface),
                border = BorderStroke(1.dp, PgColors.Border),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = PgColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "On-Device Privacy & Android Limits",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = PgColors.TextPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "All scanning runs 100% offline on your phone — no files are uploaded. Because Android isolates other apps' private data, Prysm APK Guard inspects shared files, downloads, APKs, permissions, and archives without requiring root. Definitions v${state.signatureVersion} (${state.signatureCount} checks).",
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
private fun MetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        color = PgColors.Surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, PgColors.Border)
    ) {
        Column(modifier = Modifier.padding(vertical = 14.dp, horizontal = 12.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = PgColors.TextSecondary
            )
        }
    }
}

@Composable
private fun QuickActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable(enabled = enabled, onClick = onClick),
        color = PgColors.Surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, PgColors.Border)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(accent.copy(alpha = 0.14f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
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
