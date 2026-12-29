package com.pocketguard.antivirus.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketguard.antivirus.model.JunkFileItem
import com.pocketguard.antivirus.model.SecurityCheckItem
import com.pocketguard.antivirus.ui.PocketGuardUiState
import com.pocketguard.antivirus.ui.components.FindingDetailCard
import com.pocketguard.antivirus.ui.components.GlassCard
import com.pocketguard.antivirus.ui.components.GradientActionButton
import com.pocketguard.antivirus.ui.components.MiniTelemetryGauge
import com.pocketguard.antivirus.ui.components.SeverityBadge
import com.pocketguard.antivirus.ui.components.StatusPill
import com.pocketguard.antivirus.ui.components.formatBytes
import com.pocketguard.antivirus.ui.theme.PgColors

@Composable
fun ToolsScreen(
    state: PocketGuardUiState,
    onClearCache: () -> Unit,
    onCleanRam: () -> Unit,
    onRefreshTelemetry: () -> Unit,
    onScanJunk: () -> Unit,
    onDeleteJunk: (JunkFileItem) -> Unit,
    onRunSecurityAudit: () -> Unit,
    onScanUrl: (String) -> Unit
) {
    val context = LocalContext.current
    var urlInput by remember { mutableStateOf("") }
    val mem = state.memoryStats
    val secReport = state.securityReport

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cyber Tools",
                        style = MaterialTheme.typography.headlineSmall,
                        color = PgColors.TextPrimary
                    )
                    Text(
                        text = "Separate Cache Memory & RAM cleaners, SD/Internal volumes, security audit, and link scanner.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PgColors.TextSecondary
                    )
                }
                IconButton(onClick = onRefreshTelemetry) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh telemetry", tint = PgColors.Sky)
                }
            }
        }

        // 1. RAM + Storage + Separate Cache & RAM Buttons
        item {
            GlassCard(
                borderColor = PgColors.Sky.copy(alpha = 0.45f),
                cornerRadius = 22.dp,
                showHudCorners = true,
                cornerAccent = PgColors.Sky
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Memory, contentDescription = null, tint = PgColors.Sky, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "System Telemetry & Cleaner",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = PgColors.TextPrimary
                            )
                        }
                        StatusPill(
                            text = "${mem.storageVolumes.size} VOL(S)",
                            accent = PgColors.Sky
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        MiniTelemetryGauge(
                            fraction = mem.usedRamFraction,
                            valueText = "${(mem.usedRamFraction * 100).toInt()}%",
                            label = "RAM Used",
                            accent = if (mem.isLowMemory || mem.usedRamFraction > 0.85f) PgColors.Coral else PgColors.Violet
                        )
                        MiniTelemetryGauge(
                            fraction = mem.usedStorageFraction,
                            valueText = "${(mem.usedStorageFraction * 100).toInt()}%",
                            label = "Storage",
                            accent = if (mem.usedStorageFraction > 0.88f) PgColors.Amber else PgColors.Emerald
                        )
                        MiniTelemetryGauge(
                            fraction = ((secReport?.score ?: 0) / 100f),
                            valueText = secReport?.score?.toString() ?: "—",
                            label = "Posture",
                            accent = when {
                                secReport == null -> PgColors.TextMuted
                                secReport.score >= 80 -> PgColors.Emerald
                                secReport.score >= 55 -> PgColors.Amber
                                else -> PgColors.Coral
                            }
                        )
                    }

                    // Per-volume Internal + SD card bars
                    if (mem.storageVolumes.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            mem.storageVolumes.forEach { vol ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Rounded.SdStorage,
                                                contentDescription = null,
                                                tint = if (vol.isRemovable) PgColors.Violet else PgColors.Emerald,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = vol.label,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = PgColors.TextPrimary
                                            )
                                        }
                                        Text(
                                            text = "${formatBytes(vol.freeBytes)} free / ${formatBytes(vol.totalBytes)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PgColors.TextSecondary
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(PgColors.Background)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(vol.usedFraction.coerceAtLeast(0.03f))
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(
                                                    if (vol.isRemovable) {
                                                        Brush.horizontalGradient(listOf(PgColors.Violet, PgColors.Sky))
                                                    } else {
                                                        PgColors.PrismGradient
                                                    }
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Real breakdown stats
                    Surface(
                        color = PgColors.BackgroundAlt,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, PgColors.Border)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Free RAM", style = MaterialTheme.typography.bodySmall, color = PgColors.TextSecondary)
                                Text(
                                    "${formatBytes(mem.availableRamBytes)} / ${formatBytes(mem.totalRamBytes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = PgColors.Violet
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Cleanable Cache (App + Shared)", style = MaterialTheme.typography.bodySmall, color = PgColors.TextSecondary)
                                Text(
                                    formatBytes(mem.totalCleanableCacheBytes),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = PgColors.Emerald
                                )
                            }
                        }
                    }

                    // Separate buttons: Clear Cache Memory + Clean RAM
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GradientActionButton(
                            text = if (state.isClearingCache) "Cleaning..." else "Clear Cache",
                            icon = Icons.Rounded.CleaningServices,
                            enabled = !state.isClearingCache,
                            brush = PgColors.PrismGradient,
                            modifier = Modifier.weight(1f),
                            onClick = onClearCache
                        )
                        GradientActionButton(
                            text = if (state.isCleaningRam) "Freeing..." else "Clean RAM",
                            icon = Icons.Rounded.Speed,
                            enabled = !state.isCleaningRam,
                            brush = Brush.linearGradient(listOf(PgColors.Violet, PgColors.Sky)),
                            modifier = Modifier.weight(1f),
                            onClick = onCleanRam
                        )
                    }

                    state.lastCacheCleanup?.let { res ->
                        Text(
                            text = "Cache: Freed ${formatBytes(res.bytesFreed)} (${res.filesRemoved} files • App ${formatBytes(res.appBytesFreed)} + Shared ${formatBytes(res.sharedBytesFreed)})." +
                                if (!res.hadStorageAccess) " Grant All Files Access to also clean shared thumbnails/temp files." else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = PgColors.Emerald
                        )
                    }

                    state.lastRamCleanup?.let { res ->
                        Text(
                            text = "RAM: Signalled ${res.appsStoppedCount} cached background app(s) • Free RAM: ${formatBytes(res.ramBeforeBytes)} → ${formatBytes(res.ramAfterBytes)} (+${formatBytes(res.reclaimedBytes)}).",
                            style = MaterialTheme.typography.labelSmall,
                            color = PgColors.Sky
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            runCatching { context.startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)) }
                                .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) } }
                        },
                        border = BorderStroke(1.dp, PgColors.Border),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, tint = PgColors.TextPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open Android Storage Settings (Private App Caches)", color = PgColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // 2. Junk & Leftover APK Cleaner
        item {
            GlassCard(
                borderColor = PgColors.Amber.copy(alpha = 0.35f),
                cornerRadius = 20.dp
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Junk & Leftover APK Cleaner",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = PgColors.TextPrimary
                            )
                            Text(
                                text = "Finds downloaded .apk installers, .tmp/.part files, and large ≥50 MB downloads.",
                                style = MaterialTheme.typography.bodySmall,
                                color = PgColors.TextSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = onScanJunk,
                            enabled = !state.isScanningJunk,
                            colors = ButtonDefaults.buttonColors(containerColor = PgColors.Amber, contentColor = Color(0xFF1F1602)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            if (state.isScanningJunk) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF1F1602))
                            } else {
                                Text("Find", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (state.junkFiles.isNotEmpty()) {
                        state.junkFiles.take(10).forEach { junk ->
                            Surface(
                                color = PgColors.BackgroundAlt,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, PgColors.Border)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = junk.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = PgColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${junk.category} • ${formatBytes(junk.sizeBytes)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PgColors.Amber
                                        )
                                    }
                                    IconButton(onClick = { onDeleteJunk(junk) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = PgColors.Coral, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Offline Phishing & Scam Link Checker
        item {
            GlassCard(
                borderColor = PgColors.Violet.copy(alpha = 0.45f),
                cornerRadius = 20.dp
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Link, contentDescription = null, tint = PgColors.Violet, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Phishing & Scam Link Scanner",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PgColors.TextPrimary
                        )
                    }
                    Text(
                        text = "Checks suspicious SMS/WhatsApp links offline for lookalike domains, UPI/KYC lures, IP hosts, and direct APK drops.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PgColors.TextSecondary
                    )
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        placeholder = { Text("Paste URL (e.g., http://sbi-kyc-verify.xyz)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onScanUrl(urlInput) },
                        enabled = urlInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = PgColors.Violet, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Analyze Link Offline", fontWeight = FontWeight.Bold)
                    }

                    state.urlScanResult?.let { res ->
                        Surface(
                            color = PgColors.BackgroundAlt,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, PgColors.forSeverity(res.severity).copy(alpha = 0.45f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = res.normalizedHost,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = PgColors.TextPrimary,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    SeverityBadge(res.severity)
                                }
                                if (res.findings.isEmpty()) {
                                    Text(
                                        text = "No obvious phishing markers found offline (always verify sender trust).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PgColors.Emerald
                                    )
                                } else {
                                    res.findings.forEach { FindingDetailCard(it) }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Device Security Posture Audit
        item {
            GlassCard(
                borderColor = PgColors.Emerald.copy(alpha = 0.35f),
                cornerRadius = 20.dp,
                showHudCorners = true,
                cornerAccent = PgColors.Emerald
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Security, contentDescription = null, tint = PgColors.Emerald, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Device Security Audit",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = PgColors.TextPrimary
                                )
                                Text(
                                    text = if (secReport != null) "Score: ${secReport.score}/100 • Patch ${secReport.securityPatch}" else "Inspect lock, ADB, root, encryption & patch.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PgColors.TextSecondary
                                )
                            }
                        }
                        Button(
                            onClick = onRunSecurityAudit,
                            colors = ButtonDefaults.buttonColors(containerColor = PgColors.Emerald, contentColor = Color(0xFF012219)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Audit", fontWeight = FontWeight.Bold)
                        }
                    }

                    secReport?.checks?.forEach { check ->
                        SecurityCheckRow(check = check) { action ->
                            runCatching { context.startActivity(Intent(action)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SecurityCheckRow(check: SecurityCheckItem, onOpenAction: (String) -> Unit) {
    val accent = if (check.passed) PgColors.Emerald else PgColors.forSeverity(check.severity)
    Surface(
        color = PgColors.BackgroundAlt,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (check.passed) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(check.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = PgColors.TextPrimary)
                Text(check.detail, style = MaterialTheme.typography.labelSmall, color = PgColors.TextSecondary)
            }
            if (check.actionLabel != null && check.settingsAction != null) {
                OutlinedButton(
                    onClick = { onOpenAction(check.settingsAction) },
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(check.actionLabel, style = MaterialTheme.typography.labelSmall, color = accent)
                }
            }
        }
    }
}
