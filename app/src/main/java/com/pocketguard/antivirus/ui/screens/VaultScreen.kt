package com.pocketguard.antivirus.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Source
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketguard.antivirus.model.QuarantineItem
import com.pocketguard.antivirus.model.ScanSession
import com.pocketguard.antivirus.model.ScannerSettings
import com.pocketguard.antivirus.ui.PocketGuardUiState
import com.pocketguard.antivirus.ui.components.GlassCard
import com.pocketguard.antivirus.ui.components.GradientActionButton
import com.pocketguard.antivirus.ui.components.SeverityBadge
import com.pocketguard.antivirus.ui.components.StatusPill
import com.pocketguard.antivirus.ui.components.formatBytes
import com.pocketguard.antivirus.ui.components.formatTimestamp
import com.pocketguard.antivirus.ui.theme.PgColors
import com.pocketguard.antivirus.updater.AppReleaseManifest
import com.pocketguard.antivirus.updater.AppUpdateState
import com.pocketguard.antivirus.updater.UpdateConfig
import java.util.Locale

@Composable
fun VaultScreen(
    state: PocketGuardUiState,
    onRestoreItem: (QuarantineItem) -> Unit,
    onDeleteItem: (QuarantineItem) -> Unit,
    onUpdateSettings: ((ScannerSettings) -> ScannerSettings) -> Unit,
    onClearHistory: () -> Unit,
    onCheckAppUpdates: () -> Unit,
    onDownloadAppUpdate: (AppReleaseManifest) -> Unit,
    onInstallAppUpdate: (String) -> Unit,
    onUpdateDefinitions: () -> Unit,
    onSaveUpdateConfig: (String, String) -> Unit,
    onUpdateAutoSyncConfig: ((UpdateConfig) -> UpdateConfig) -> Unit
) {
    // Collapsible states: Quarantine opens automatically only when items exist;
    // Engine & History stay cleanly collapsed by default.
    var quarantineExpanded by rememberSaveable(state.quarantineItems.isNotEmpty()) {
        mutableStateOf(state.quarantineItems.isNotEmpty())
    }
    var engineExpanded by rememberSaveable { mutableStateOf(false) }
    var historyExpanded by rememberSaveable { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            containerColor = Color(0xEE0B162C),
            titleContentColor = PgColors.TextPrimary,
            textContentColor = PgColors.TextSecondary,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteSweep,
                    contentDescription = null,
                    tint = PgColors.Coral
                )
            },
            title = { Text("Clear scan history?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This removes all ${state.scanHistory.size} saved scan session record(s). Your quarantined files and engine settings will not be affected."
                )
            },
            confirmButton = {
                GlassCapsuleButton(
                    text = "Clear All",
                    accent = PgColors.Coral,
                    onClick = {
                        onClearHistory()
                        showClearHistoryDialog = false
                    },
                    modifier = Modifier.width(120.dp)
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearHistoryDialog = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = PgColors.TextSecondary)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Vault",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = PgColors.TextPrimary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Isolation, cloud updates, engine & history",
                        style = MaterialTheme.typography.bodySmall,
                        color = PgColors.TextSecondary
                    )
                }
                StatusPill(
                    text = if (state.quarantineItems.isEmpty()) "SEALED" else "${state.quarantineItems.size} ISOLATED",
                    accent = if (state.quarantineItems.isEmpty()) PgColors.Emerald else PgColors.Amber
                )
            }
        }

        // Liquid Glass Summary Strip
        item {
            VaultSummaryStrip(
                quarantineCount = state.quarantineItems.size,
                signatureCount = state.signatureCount,
                isUnlimitedSize = state.settings.isUnlimitedFileSize,
                maxSizeMb = state.settings.maxFileSizeMb
            )
        }

        // Online Updates card (with nested dropdowns for schedule & source)
        item {
            OnlineUpdatesGlassCard(
                state = state,
                onCheckAppUpdates = onCheckAppUpdates,
                onDownloadAppUpdate = onDownloadAppUpdate,
                onInstallAppUpdate = onInstallAppUpdate,
                onUpdateDefinitions = onUpdateDefinitions,
                onSaveUpdateConfig = onSaveUpdateConfig,
                onUpdateAutoSyncConfig = onUpdateAutoSyncConfig
            )
        }

        // Quarantine Vault dropdown
        item {
            val qCount = state.quarantineItems.size
            CollapsibleGlassSection(
                icon = Icons.Rounded.Lock,
                accent = if (qCount > 0) PgColors.Amber else PgColors.Emerald,
                title = "Quarantine Vault",
                subtitle = if (qCount > 0) {
                    "$qCount isolated threat payload(s) awaiting action"
                } else {
                    "No isolated files • Vault protected"
                },
                badgeText = "$qCount",
                expanded = quarantineExpanded,
                onToggle = { quarantineExpanded = !quarantineExpanded }
            ) {
                if (state.quarantineItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(18.dp))
                            .padding(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(PgColors.EmeraldSoft, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = PgColors.Emerald,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Flagged files moved to Quarantine are stripped of execute permissions and stored privately as .qtn payloads.",
                                style = MaterialTheme.typography.bodySmall,
                                color = PgColors.TextSecondary
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        state.quarantineItems.forEach { item ->
                            QuarantineGlassItem(
                                item = item,
                                onRestore = { onRestoreItem(item) },
                                onDelete = { onDeleteItem(item) }
                            )
                        }
                    }
                }
            }
        }

        // Scanner Engine dropdown
        item {
            val sizeSummary = if (state.settings.isUnlimitedFileSize) {
                "Unlimited"
            } else {
                "${state.settings.maxFileSizeMb} MB"
            }
            val tags = buildList {
                add(sizeSummary)
                if (state.settings.deepArchiveInspection) add("Deep APK")
                if (state.settings.strictSideloadWarnings) add("Strict")
            }
            CollapsibleGlassSection(
                icon = Icons.Rounded.Tune,
                accent = PgColors.Violet,
                title = "Scanner Engine",
                subtitle = tags.joinToString(" • "),
                badgeText = if (state.settings.isUnlimitedFileSize) "∞ MAX" else "${state.settings.maxFileSizeMb}M",
                expanded = engineExpanded,
                onToggle = { engineExpanded = !engineExpanded }
            ) {
                // Definitions info strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "DEFINITIONS",
                            style = MaterialTheme.typography.labelSmall,
                            color = PgColors.TextMuted
                        )
                        Text(
                            text = state.signatureVersion,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = PgColors.Emerald
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "RULES & HASHES",
                            style = MaterialTheme.typography.labelSmall,
                            color = PgColors.TextMuted
                        )
                        Text(
                            text = "${state.signatureCount} active checks",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = PgColors.TextPrimary
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                GlassToggleRow(
                    title = "Deep Archive / APK Inspection",
                    subtitle = "Inspect ZIP/APK entries for Zip-Slip, nested payloads, and suspicious markers.",
                    checked = state.settings.deepArchiveInspection,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(deepArchiveInspection = v) } }
                )

                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.07f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                GlassToggleRow(
                    title = "Strict Sideload Warnings",
                    subtitle = "Raise risk score for APKs installed outside official app stores.",
                    checked = state.settings.strictSideloadWarnings,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(strictSideloadWarnings = v) } }
                )

                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.07f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                GlassToggleRow(
                    title = "Include Hidden Files",
                    subtitle = "Scan dotfiles and hidden folders inside scanned directories.",
                    checked = state.settings.includeHiddenFiles,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(includeHiddenFiles = v) } }
                )

                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.07f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                // Unlimited File Size toggle + optional custom cap slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Unlimited File Size",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = PgColors.TextPrimary
                            )
                            if (state.settings.isUnlimitedFileSize) {
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Rounded.AllInclusive,
                                    contentDescription = "Unlimited",
                                    tint = PgColors.Emerald,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = if (state.settings.isUnlimitedFileSize) {
                                "Scans files and APKs of any size without skipping large packages."
                            } else {
                                "Custom cap active: files larger than ${state.settings.maxFileSizeMb} MB are skipped."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = PgColors.TextSecondary
                        )
                    }
                    Switch(
                        checked = state.settings.isUnlimitedFileSize,
                        onCheckedChange = { unlimited ->
                            onUpdateSettings {
                                it.copy(maxFileSizeMb = if (unlimited) 0 else 100)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF021622),
                            checkedTrackColor = PgColors.Emerald,
                            uncheckedThumbColor = PgColors.TextSecondary,
                            uncheckedTrackColor = Color.White.copy(alpha = 0.12f)
                        )
                    )
                }

                AnimatedVisibility(
                    visible = !state.settings.isUnlimitedFileSize,
                    enter = expandVertically(tween(240)) + fadeIn(tween(200)),
                    exit = shrinkVertically(tween(200)) + fadeOut(tween(150))
                ) {
                    Column(modifier = Modifier.padding(top = 10.dp)) {
                        val currentCap = state.settings.maxFileSizeMb.coerceIn(10, 500)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Custom Size Limit",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = PgColors.TextSecondary
                            )
                            Surface(
                                color = PgColors.SkySoft,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, PgColors.Sky.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "$currentCap MB",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PgColors.Sky,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Slider(
                            value = currentCap.toFloat(),
                            onValueChange = { mb ->
                                onUpdateSettings { it.copy(maxFileSizeMb = mb.toInt().coerceIn(10, 500)) }
                            },
                            valueRange = 10f..500f,
                            steps = 48,
                            colors = SliderDefaults.colors(
                                thumbColor = PgColors.Sky,
                                activeTrackColor = PgColors.Sky,
                                inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                            )
                        )
                    }
                }
            }
        }

        // Scan History dropdown
        item {
            val count = state.scanHistory.size
            val lastSession = state.scanHistory.firstOrNull()
            CollapsibleGlassSection(
                icon = Icons.Rounded.History,
                accent = PgColors.Sky,
                title = "Scan History",
                subtitle = if (lastSession == null) {
                    "No completed scans yet"
                } else {
                    "Last: ${lastSession.type} • ${formatTimestamp(lastSession.timestampMillis)}"
                },
                badgeText = "$count",
                expanded = historyExpanded,
                onToggle = { historyExpanded = !historyExpanded }
            ) {
                if (state.scanHistory.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Text(
                            text = "Your completed file, folder, full storage, and app audits will appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PgColors.TextSecondary
                        )
                    }
                } else {
                    val shown = state.scanHistory.take(20)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (count > shown.size) {
                                "Recent ${shown.size} of $count sessions"
                            } else {
                                "$count saved session(s)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = PgColors.TextMuted
                        )
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { showClearHistoryDialog = true },
                            color = PgColors.CoralSoft,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, PgColors.Coral.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = null,
                                    tint = PgColors.Coral,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "Clear History",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = PgColors.Coral
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        shown.forEach { session ->
                            HistoryGlassRow(session)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultSummaryStrip(
    quarantineCount: Int,
    signatureCount: Int,
    isUnlimitedSize: Boolean,
    maxSizeMb: Int
) {
    GlassCard(cornerRadius = 24.dp, borderColor = Color.White.copy(alpha = 0.22f)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            SummaryMetric(
                value = "$quarantineCount",
                label = "QUARANTINED",
                accent = if (quarantineCount > 0) PgColors.Amber else PgColors.Emerald,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(30.dp)
                    .background(Color.White.copy(alpha = 0.12f))
            )
            SummaryMetric(
                value = "$signatureCount",
                label = "CHECKS",
                accent = PgColors.Sky,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(30.dp)
                    .background(Color.White.copy(alpha = 0.12f))
            )
            SummaryMetric(
                value = if (isUnlimitedSize) "∞" else "${maxSizeMb}M",
                label = "MAX SIZE",
                accent = PgColors.Violet,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SummaryMetric(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = accent,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = PgColors.TextMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun CollapsibleGlassSection(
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
        label = "sectionChevron"
    )
    GlassCard(
        borderColor = if (expanded) accent.copy(alpha = 0.45f) else PgColors.Border,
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
                    .border(
                        width = 1.dp,
                        color = accent.copy(alpha = 0.42f),
                        shape = RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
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
                    style = MaterialTheme.typography.labelSmall,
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
                modifier = Modifier
                    .size(22.dp)
                    .rotate(chevronRotation)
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
                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.08f),
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                content()
            }
        }
    }
}

@Composable
private fun NestedDropdownRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(240, easing = FastOutSlowInEasing),
        label = "nestedChevron"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = if (expanded) 0.07f else 0.04f))
            .border(
                width = 1.dp,
                color = if (expanded) accent.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.09f),
                shape = RoundedCornerShape(18.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = PgColors.TextPrimary
                )
                Text(
                    text = summary,
                    style = MaterialTheme.typography.labelSmall,
                    color = PgColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = PgColors.TextSecondary,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(chevronRotation)
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(240, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(200, easing = FastOutSlowInEasing)) + fadeOut(tween(120))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                content()
            }
        }
    }
}

@Composable
private fun OnlineUpdatesGlassCard(
    state: PocketGuardUiState,
    onCheckAppUpdates: () -> Unit,
    onDownloadAppUpdate: (AppReleaseManifest) -> Unit,
    onInstallAppUpdate: (String) -> Unit,
    onUpdateDefinitions: () -> Unit,
    onSaveUpdateConfig: (String, String) -> Unit,
    onUpdateAutoSyncConfig: ((UpdateConfig) -> UpdateConfig) -> Unit
) {
    var showSchedule by rememberSaveable { mutableStateOf(false) }
    var showSourceEditor by rememberSaveable { mutableStateOf(false) }
    var repoDraft by remember(state.updateConfig.githubRepo) { mutableStateOf(state.updateConfig.githubRepo) }
    var feedDraft by remember(state.updateConfig.definitionsUrl) { mutableStateOf(state.updateConfig.definitionsUrl) }

    val intervalLabel = when (state.updateConfig.autoUpdateIntervalHours) {
        12 -> "Every 12h"
        24 -> "Daily"
        168 -> "Weekly"
        else -> "Every ${state.updateConfig.autoUpdateIntervalHours}h"
    }
    val scheduleSummary = if (state.updateConfig.autoUpdateDefinitions) {
        "$intervalLabel • ${if (state.updateConfig.autoUpdateWifiOnly) "Wi-Fi only" else "Any network"}"
    } else {
        "Manual sync only"
    }

    GlassCard(
        borderColor = PgColors.Sky.copy(alpha = 0.42f),
        cornerRadius = 26.dp,
        showHudCorners = true,
        cornerAccent = PgColors.Sky
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(PgColors.Sky.copy(alpha = 0.30f), PgColors.Violet.copy(alpha = 0.16f))
                            )
                        )
                        .border(1.dp, PgColors.Sky.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDownload,
                        contentDescription = null,
                        tint = PgColors.Sky,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Online Updates",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PgColors.TextPrimary
                    )
                    Text(
                        text = "v${state.currentVersionName} • ${
                            if (state.updateConfig.lastDefinitionsSyncMillis > 0L) {
                                "Defs ${formatTimestamp(state.updateConfig.lastDefinitionsSyncMillis)}"
                            } else {
                                "Built-in definitions"
                            }
                        }",
                        style = MaterialTheme.typography.bodySmall,
                        color = PgColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                StatusPill(
                    text = if (state.updateConfig.autoUpdateDefinitions) "AUTO" else "MANUAL",
                    accent = if (state.updateConfig.autoUpdateDefinitions) PgColors.Emerald else PgColors.Amber
                )
            }

            // Primary Capsule Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (com.pocketguard.antivirus.BuildConfig.ENABLE_SELF_UPDATE) {
                    GradientActionButton(
                        text = "Check App",
                        icon = Icons.Rounded.SystemUpdate,
                        enabled = state.appUpdateState !is AppUpdateState.Checking &&
                            state.appUpdateState !is AppUpdateState.Downloading,
                        modifier = Modifier.weight(1f),
                        onClick = onCheckAppUpdates
                    )
                }
                GlassCapsuleButton(
                    text = if (state.isUpdatingDefinitions) "Syncing..." else "Update Defs",
                    icon = if (state.isUpdatingDefinitions) null else Icons.Rounded.Sync,
                    loading = state.isUpdatingDefinitions,
                    accent = PgColors.Sky,
                    enabled = !state.isUpdatingDefinitions,
                    heightDp = 52,
                    modifier = Modifier.weight(1f),
                    onClick = onUpdateDefinitions
                )
            }
            if (!com.pocketguard.antivirus.BuildConfig.ENABLE_SELF_UPDATE) {
                Text(
                    text = "App updates are delivered automatically via Google Play.",
                    style = MaterialTheme.typography.labelSmall,
                    color = PgColors.TextMuted
                )
            }

            // Dynamic update status cards
            when (val u = state.appUpdateState) {
                AppUpdateState.Idle -> Unit
                AppUpdateState.Checking -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = PgColors.Sky
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Checking HTTPS release manifest...",
                            style = MaterialTheme.typography.bodySmall,
                            color = PgColors.TextSecondary
                        )
                    }
                }
                is AppUpdateState.UpToDate -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(PgColors.EmeraldSoft)
                            .border(1.dp, PgColors.Emerald.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = PgColors.Emerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Up to date (v${u.currentVersionName})",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = PgColors.Emerald
                        )
                    }
                }
                is AppUpdateState.UpdateAvailable -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(PgColors.EmeraldSoft)
                            .border(1.dp, PgColors.Emerald.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Update available: v${u.manifest.versionName}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PgColors.Emerald
                        )
                        if (u.manifest.notes.isNotBlank()) {
                            Text(
                                text = u.manifest.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = PgColors.TextPrimary
                            )
                        }
                        GradientActionButton(
                            text = "Download & Verify APK",
                            icon = Icons.Rounded.CloudDownload,
                            onClick = { onDownloadAppUpdate(u.manifest) }
                        )
                    }
                }
                is AppUpdateState.Downloading -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Downloading v${u.manifest.versionName} (${formatBytes(u.bytesRead)}${if (u.totalBytes > 0) " / ${formatBytes(u.totalBytes)}" else ""})",
                            style = MaterialTheme.typography.bodySmall,
                            color = PgColors.TextPrimary
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(u.progress.coerceIn(0.05f, 1f))
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(PgColors.PrismTriGradient)
                            )
                        }
                    }
                }
                is AppUpdateState.ReadyToInstall -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(PgColors.EmeraldSoft)
                            .border(1.dp, PgColors.Emerald.copy(alpha = 0.50f), RoundedCornerShape(18.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = PgColors.Emerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "v${u.manifest.versionName} verified (SHA-256 OK)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = PgColors.Emerald
                            )
                        }
                        GradientActionButton(
                            text = "Install Update",
                            icon = Icons.Rounded.SystemUpdate,
                            onClick = { onInstallAppUpdate(u.apkPath) }
                        )
                    }
                }
                is AppUpdateState.Error -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(PgColors.AmberSoft)
                            .border(1.dp, PgColors.Amber.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = PgColors.Amber,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = u.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = PgColors.Amber
                        )
                    }
                }
            }

            state.definitionsStatusMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = PgColors.TextSecondary
                )
            }

            // Nested Dropdown 1: Auto-Update Schedule
            NestedDropdownRow(
                icon = Icons.Rounded.Schedule,
                accent = PgColors.Emerald,
                title = "Auto-Update Schedule",
                summary = scheduleSummary,
                expanded = showSchedule,
                onToggle = { showSchedule = !showSchedule }
            ) {
                GlassToggleRow(
                    title = "Automatic Definition Updates",
                    subtitle = "Sync new threat hashes via JobScheduler & on app launch.",
                    checked = state.updateConfig.autoUpdateDefinitions,
                    onCheckedChange = { enabled ->
                        onUpdateAutoSyncConfig { it.copy(autoUpdateDefinitions = enabled) }
                    }
                )

                AnimatedVisibility(visible = state.updateConfig.autoUpdateDefinitions) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassToggleRow(
                            title = "Wi-Fi Only",
                            subtitle = "Wait for unmetered Wi-Fi before background sync.",
                            checked = state.updateConfig.autoUpdateWifiOnly,
                            onCheckedChange = { wifiOnly ->
                                onUpdateAutoSyncConfig { it.copy(autoUpdateWifiOnly = wifiOnly) }
                            }
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "SYNC FREQUENCY",
                                style = MaterialTheme.typography.labelSmall,
                                color = PgColors.TextMuted
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val options = listOf(12 to "Every 12h", 24 to "Daily", 168 to "Weekly")
                                options.forEach { (hours, label) ->
                                    val selected = state.updateConfig.autoUpdateIntervalHours == hours
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(
                                                if (selected) PgColors.EmeraldSoft else Color.White.copy(alpha = 0.05f)
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = if (selected) PgColors.Emerald.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.12f),
                                                shape = RoundedCornerShape(999.dp)
                                            )
                                            .clickable {
                                                onUpdateAutoSyncConfig { it.copy(autoUpdateIntervalHours = hours) }
                                            }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) PgColors.Emerald else PgColors.TextSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        if (state.updateConfig.lastAutoSyncResult.isNotBlank()) {
                            Text(
                                text = "${state.updateConfig.lastAutoSyncResult} (${formatTimestamp(state.updateConfig.lastAutoSyncAttemptMillis)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = PgColors.TextMuted
                            )
                        }
                    }
                }
            }

            // Nested Dropdown 2: Update Source
            NestedDropdownRow(
                icon = Icons.Rounded.Source,
                accent = PgColors.Sky,
                title = "Update Source",
                summary = state.updateConfig.githubRepo.ifBlank { "Custom HTTPS source" },
                expanded = showSourceEditor,
                onToggle = { showSourceEditor = !showSourceEditor }
            ) {
                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PgColors.Sky,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
                    focusedLabelColor = PgColors.Sky,
                    unfocusedLabelColor = PgColors.TextMuted,
                    focusedTextColor = PgColors.TextPrimary,
                    unfocusedTextColor = PgColors.TextPrimary,
                    cursorColor = PgColors.Sky
                )
                OutlinedTextField(
                    value = repoDraft,
                    onValueChange = { repoDraft = it },
                    label = { Text("GitHub Repo (owner/repo)") },
                    placeholder = { Text("username/Prysm-APK-Guard") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = feedDraft,
                    onValueChange = { feedDraft = it },
                    label = { Text("Custom signatures.json HTTPS URL (optional)") },
                    placeholder = { Text("https://.../signatures.json") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                GlassCapsuleButton(
                    text = "Save Update Source",
                    icon = Icons.Rounded.CheckCircle,
                    accent = PgColors.Sky,
                    heightDp = 44,
                    onClick = {
                        onSaveUpdateConfig(repoDraft, feedDraft)
                        showSourceEditor = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun QuarantineGlassItem(
    item: QuarantineItem,
    onRestore: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = PgColors.forSeverity(item.severity)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.originalName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = PgColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.threatTitle} • ${formatBytes(item.sizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = PgColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            SeverityBadge(item.severity)
        }
        Text(
            text = "Original: ${item.originalPath}",
            style = MaterialTheme.typography.labelSmall,
            color = PgColors.TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassCapsuleButton(
                text = "Restore",
                icon = Icons.Rounded.Restore,
                accent = PgColors.Sky,
                heightDp = 40,
                modifier = Modifier.weight(1f),
                onClick = onRestore
            )
            GlassCapsuleButton(
                text = "Delete",
                icon = Icons.Rounded.DeleteOutline,
                accent = PgColors.Coral,
                heightDp = 40,
                modifier = Modifier.weight(1f),
                onClick = onDelete
            )
        }
    }
}

@Composable
private fun GlassToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = PgColors.TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = PgColors.TextSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF021622),
                checkedTrackColor = PgColors.Emerald,
                uncheckedThumbColor = PgColors.TextSecondary,
                uncheckedTrackColor = Color.White.copy(alpha = 0.12f)
            )
        )
    }
}

@Composable
private fun GlassCapsuleButton(
    text: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    loading: Boolean = false,
    enabled: Boolean = true,
    heightDp: Int = 46
) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .height(heightDp.dp)
            .clip(shape)
            .background(
                if (enabled) accent.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.05f)
            )
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    listOf(
                        Color.White.copy(alpha = if (enabled) 0.28f else 0.08f),
                        accent.copy(alpha = if (enabled) 0.58f else 0.18f)
                    )
                ),
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = accent
                )
                Spacer(Modifier.width(7.dp))
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) accent else PgColors.TextMuted,
                    modifier = Modifier.size(17.dp)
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
private fun HistoryGlassRow(session: ScanSession) {
    val hasThreats = session.threatsFound > 0
    val statusColor = if (hasThreats) PgColors.Coral else PgColors.Emerald
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(1.dp, statusColor.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = session.type,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = PgColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${formatTimestamp(session.timestampMillis)} • ${session.itemsScanned} item(s) • ${
                    String.format(Locale.US, "%.1fs", session.durationMillis / 1000.0)
                }",
                style = MaterialTheme.typography.labelSmall,
                color = PgColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Surface(
            color = statusColor.copy(alpha = 0.14f),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.40f))
        ) {
            Text(
                text = if (hasThreats) "${session.threatsFound} threat(s)" else "Clean",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = statusColor,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }
    }
}
