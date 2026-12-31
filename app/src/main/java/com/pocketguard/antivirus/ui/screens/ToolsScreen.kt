package com.pocketguard.antivirus.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    var urlInput by rememberSaveable { mutableStateOf("") }
    val mem = state.memoryStats
    val secReport = state.securityReport

    // Clean collapsible accordion states
    var storageExpanded by rememberSaveable { mutableStateOf(false) }
    var junkExpanded by rememberSaveable(state.junkFiles.isNotEmpty()) {
        mutableStateOf(state.junkFiles.isNotEmpty())
    }
    var linkExpanded by rememberSaveable(state.urlScanResult != null) {
        mutableStateOf(state.urlScanResult != null)
    }
    var auditExpanded by rememberSaveable(secReport != null) {
        mutableStateOf(secReport != null)
    }

    val totalJunkBytes = state.junkFiles.sumOf { it.sizeBytes }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Tools",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = PgColors.TextPrimary
                    )
                    Text(
                        text = "Cleaner, storage, link scanner & security audit",
                        style = MaterialTheme.typography.bodySmall,
                        color = PgColors.TextSecondary
                    )
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(PgColors.SkySoft)
                        .border(1.dp, PgColors.Sky.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .clickable(onClick = onRefreshTelemetry),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh telemetry",
                        tint = PgColors.Sky,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Compact Always-Visible Telemetry & Quick Cleaner Card
        item {
            GlassCard(
                borderColor = PgColors.Sky.copy(alpha = 0.45f),
                cornerRadius = 26.dp,
                showHudCorners = true,
                cornerAccent = PgColors.Sky
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Memory, contentDescription = null, tint = PgColors.Sky, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Quick System Cleaner",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = PgColors.TextPrimary
                            )
                        }
                        StatusPill(
                            text = formatBytes(mem.totalCleanableCacheBytes) + " CACHE",
                            accent = PgColors.Emerald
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

                    // Separate Clear Cache + Clean RAM buttons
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
                        if (com.pocketguard.antivirus.BuildConfig.ENABLE_TASK_KILLER) {
                            GradientActionButton(
                                text = if (state.isCleaningRam) "Freeing..." else "Clean RAM",
                                icon = Icons.Rounded.Speed,
                                enabled = !state.isCleaningRam,
                                brush = Brush.linearGradient(listOf(PgColors.Violet, PgColors.Sky)),
                                modifier = Modifier.weight(1f),
                                onClick = onCleanRam
                            )
                        } else {
                            GradientActionButton(
                                text = "Manage Apps",
                                icon = Icons.Rounded.Settings,
                                brush = Brush.linearGradient(listOf(PgColors.Violet, PgColors.Sky)),
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS)) }
                                        .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)) } }
                                        .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) } }
                                }
                            )
                        }
                    }

                    // Inline Cache result
                    state.lastCacheCleanup?.let { res ->
                        Surface(
                            color = PgColors.EmeraldSoft,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, PgColors.Emerald.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "Cache: Freed ${formatBytes(res.bytesFreed)} (${res.filesRemoved} files • App ${formatBytes(res.appBytesFreed)} + Shared ${formatBytes(res.sharedBytesFreed)})." +
                                    if (!res.hadStorageAccess) " Grant All Files Access for shared thumbnails/temp files." else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = PgColors.Emerald,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    // Inline RAM result (Android 14–17 honest reporting + Force Stop button)
                    state.lastRamCleanup?.let { res ->
                        val noteColor = if (res.restrictedByOs) PgColors.Amber else PgColors.Sky
                        Surface(
                            color = if (res.restrictedByOs) PgColors.AmberSoft else PgColors.SkySoft,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, noteColor.copy(alpha = 0.35f))
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (res.restrictedByOs) {
                                        val osLabel = res.androidReleaseLabel.ifBlank { "14+" }
                                        "Android $osLabel restricts third-party apps from killing other apps' RAM. Reclaimed ${formatBytes(res.ownHeapFreedBytes)} from Prysm's heap (OS free RAM: ${formatBytes(res.ramBeforeBytes)} → ${formatBytes(res.ramAfterBytes)})."
                                    } else {
                                        "RAM: Signalled ${res.appsStoppedCount} cached app(s) • Free RAM: ${formatBytes(res.ramBeforeBytes)} → ${formatBytes(res.ramAfterBytes)} (+${formatBytes(res.reclaimedBytes)}, Prysm +${formatBytes(res.ownHeapFreedBytes)})."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = noteColor
                                )
                                if (res.restrictedByOs) {
                                    ToolsCapsuleButton(
                                        text = "Open Force Stop Apps",
                                        icon = Icons.Rounded.Speed,
                                        accent = PgColors.Violet,
                                        heightDp = 38,
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = {
                                            runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS)) }
                                                .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)) } }
                                                .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) } }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Dropdown 1: Storage Volumes & System Settings
        item {
            ToolsCollapsibleSection(
                icon = Icons.Rounded.SdStorage,
                accent = PgColors.Emerald,
                title = "Storage & System Controls",
                subtitle = "${mem.storageVolumes.size} volume(s) • ${formatBytes(mem.freeStorageBytes)} free • Free RAM ${formatBytes(mem.availableRamBytes)}",
                badgeText = "${mem.storageVolumes.size} VOL",
                expanded = storageExpanded,
                onToggle = { storageExpanded = !storageExpanded }
            ) {
                if (mem.storageVolumes.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        mem.storageVolumes.forEach { vol ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.SdStorage,
                                            contentDescription = null,
                                            tint = if (vol.isRemovable) PgColors.Violet else PgColors.Emerald,
                                            modifier = Modifier.size(15.dp)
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
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.White.copy(alpha = 0.08f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(vol.usedFraction.coerceAtLeast(0.03f))
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(
                                                if (vol.isRemovable) Brush.horizontalGradient(listOf(PgColors.Violet, PgColors.Sky))
                                                else PgColors.PrismGradient
                                            )
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                // Memory & cache breakdown pill card
                Surface(
                    color = Color.White.copy(alpha = 0.045f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Free / Total RAM", style = MaterialTheme.typography.bodySmall, color = PgColors.TextSecondary)
                            Text(
                                "${formatBytes(mem.availableRamBytes)} / ${formatBytes(mem.totalRamBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = PgColors.Violet
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Prysm App Cache", style = MaterialTheme.typography.bodySmall, color = PgColors.TextSecondary)
                            Text(
                                formatBytes(mem.appCacheBytes),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = PgColors.Sky
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Shared Temp / Thumbnails", style = MaterialTheme.typography.bodySmall, color = PgColors.TextSecondary)
                            Text(
                                formatBytes(mem.sharedCacheBytes),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = PgColors.Emerald
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ToolsCapsuleButton(
                        text = "Force Stop Apps",
                        icon = Icons.Rounded.Speed,
                        accent = PgColors.Violet,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS)) }
                                .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)) } }
                                .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) } }
                        }
                    )
                    ToolsCapsuleButton(
                        text = "App Caches",
                        icon = Icons.Rounded.Settings,
                        accent = PgColors.Sky,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            runCatching { context.startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)) }
                                .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) } }
                        }
                    )
                }
            }
        }

        // Dropdown 2: Junk & Leftover APK Cleaner
        item {
            ToolsCollapsibleSection(
                icon = Icons.Rounded.DeleteSweep,
                accent = PgColors.Amber,
                title = "Junk & Leftover APKs",
                subtitle = if (state.junkFiles.isEmpty()) {
                    "Find .apk installers, .tmp/.part & ≥50 MB downloads"
                } else {
                    "${state.junkFiles.size} item(s) • ${formatBytes(totalJunkBytes)} found"
                },
                badgeText = if (state.junkFiles.isEmpty()) "SCAN" else "${state.junkFiles.size}",
                expanded = junkExpanded,
                onToggle = { junkExpanded = !junkExpanded }
            ) {
                ToolsCapsuleButton(
                    text = if (state.isScanningJunk) "Scanning Junk..." else "Scan Leftover APKs & Temp Files",
                    icon = if (state.isScanningJunk) null else Icons.Rounded.DeleteSweep,
                    loading = state.isScanningJunk,
                    enabled = !state.isScanningJunk,
                    accent = PgColors.Amber,
                    heightDp = 44,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onScanJunk
                )

                if (state.junkFiles.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.junkFiles.take(15).forEach { junk ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.045f))
                                    .border(1.dp, PgColors.Amber.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                                    .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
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
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete",
                                        tint = PgColors.Coral,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Dropdown 3: Phishing & Scam Link Scanner
        item {
            val lastUrl = state.urlScanResult
            ToolsCollapsibleSection(
                icon = Icons.Rounded.Link,
                accent = PgColors.Violet,
                title = "Phishing Link Scanner",
                subtitle = if (lastUrl == null) {
                    "Offline check for UPI/KYC lures, IP hosts & fake domains"
                } else {
                    "Last: ${lastUrl.normalizedHost} • ${lastUrl.severity.label}"
                },
                badgeText = lastUrl?.severity?.label?.uppercase() ?: "URL",
                expanded = linkExpanded,
                onToggle = { linkExpanded = !linkExpanded }
            ) {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    placeholder = { Text("Paste link (e.g., http://sbi-kyc.xyz)") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Link, contentDescription = null, tint = PgColors.Violet, modifier = Modifier.size(18.dp))
                    },
                    trailingIcon = {
                        if (urlInput.isNotEmpty()) {
                            IconButton(onClick = { urlInput = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear URL", tint = PgColors.TextSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PgColors.Violet,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                        focusedContainerColor = Color(0x280E1B33),
                        unfocusedContainerColor = Color(0x200E1B33),
                        focusedTextColor = PgColors.TextPrimary,
                        unfocusedTextColor = PgColors.TextPrimary,
                        focusedPlaceholderColor = PgColors.TextMuted,
                        unfocusedPlaceholderColor = PgColors.TextMuted,
                        cursorColor = PgColors.Violet
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                ToolsCapsuleButton(
                    text = "Analyze Link Offline",
                    icon = Icons.Rounded.Security,
                    accent = PgColors.Violet,
                    enabled = urlInput.isNotBlank(),
                    heightDp = 44,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onScanUrl(urlInput) }
                )

                lastUrl?.let { res ->
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = Color.White.copy(alpha = 0.045f),
                        shape = RoundedCornerShape(18.dp),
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
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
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

        // Dropdown 4: Device Security Posture Audit
        item {
            ToolsCollapsibleSection(
                icon = Icons.Rounded.Security,
                accent = PgColors.Emerald,
                title = "Device Security Audit",
                subtitle = if (secReport == null) {
                    "Inspect lock, ADB, root, encryption & patch level"
                } else {
                    "Score ${secReport.score}/100 • Patch ${secReport.securityPatch}"
                },
                badgeText = secReport?.let { "${it.score}/100" } ?: "AUDIT",
                expanded = auditExpanded,
                onToggle = { auditExpanded = !auditExpanded }
            ) {
                ToolsCapsuleButton(
                    text = if (secReport == null) "Run Security Audit" else "Re-Run Security Audit",
                    icon = Icons.Rounded.Security,
                    accent = PgColors.Emerald,
                    heightDp = 44,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onRunSecurityAudit
                )

                if (secReport != null && secReport.checks.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        secReport.checks.forEach { check ->
                            SecurityCheckGlassRow(check = check) { action ->
                                runCatching { context.startActivity(Intent(action)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolsCollapsibleSection(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    badgeText: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "toolsChevron"
    )
    GlassCard(
        borderColor = if (expanded) accent.copy(alpha = 0.48f) else PgColors.Border,
        cornerRadius = 24.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(accent.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f))
                        )
                    )
                    .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PgColors.TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = PgColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                color = accent.copy(alpha = 0.16f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
            ) {
                Text(
                    text = badgeText,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = PgColors.TextSecondary,
                modifier = Modifier.size(22.dp).rotate(chevronRotation)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(260, easing = FastOutSlowInEasing)) + fadeIn(tween(200)),
            exit = shrinkVertically(tween(220, easing = FastOutSlowInEasing)) + fadeOut(tween(140))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
            ) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(bottom = 12.dp))
                content()
            }
        }
    }
}

@Composable
private fun ToolsCapsuleButton(
    text: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    loading: Boolean = false,
    enabled: Boolean = true,
    heightDp: Int = 42
) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .height(heightDp.dp)
            .clip(shape)
            .background(if (enabled) accent.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.05f))
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    listOf(
                        Color.White.copy(alpha = if (enabled) 0.25f else 0.08f),
                        accent.copy(alpha = if (enabled) 0.58f else 0.18f)
                    )
                ),
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp)) {
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = accent)
                Spacer(Modifier.width(7.dp))
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) accent else PgColors.TextMuted,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (enabled) accent else PgColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SecurityCheckGlassRow(check: SecurityCheckItem, onOpenAction: (String) -> Unit) {
    val accent = if (check.passed) PgColors.Emerald else PgColors.forSeverity(check.severity)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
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
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = check.title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = PgColors.TextPrimary
            )
            Text(
                text = check.detail,
                style = MaterialTheme.typography.labelSmall,
                color = PgColors.TextSecondary
            )
        }
        if (check.actionLabel != null && check.settingsAction != null) {
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onOpenAction(check.settingsAction) },
                color = accent.copy(alpha = 0.16f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.50f))
            ) {
                Text(
                    text = check.actionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}
