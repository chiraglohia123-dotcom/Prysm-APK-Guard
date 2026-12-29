package com.pocketguard.antivirus.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketguard.antivirus.model.QuarantineItem
import com.pocketguard.antivirus.model.ScanSession
import com.pocketguard.antivirus.model.ScannerSettings
import com.pocketguard.antivirus.ui.PocketGuardUiState
import com.pocketguard.antivirus.ui.components.SeverityBadge
import com.pocketguard.antivirus.ui.components.formatBytes
import com.pocketguard.antivirus.ui.components.formatTimestamp
import com.pocketguard.antivirus.ui.theme.PgColors
import com.pocketguard.antivirus.updater.AppReleaseManifest
import com.pocketguard.antivirus.updater.AppUpdateState
import com.pocketguard.antivirus.updater.UpdateConfig

@Composable
fun VaultScreen(
    state: PocketGuardUiState,
    onRestoreItem: (QuarantineItem) -> Unit,
    onDeleteItem: (QuarantineItem) -> Unit,
    onUpdateSettings: ((ScannerSettings) -> ScannerSettings) -> Unit,
    onCheckAppUpdates: () -> Unit,
    onDownloadAppUpdate: (AppReleaseManifest) -> Unit,
    onInstallAppUpdate: (String) -> Unit,
    onUpdateDefinitions: () -> Unit,
    onSaveUpdateConfig: (String, String) -> Unit,
    onUpdateAutoSyncConfig: ((UpdateConfig) -> UpdateConfig) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Vault & Updates",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = PgColors.TextPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Quarantine isolation, HTTPS app & signature updates, and scan history.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PgColors.TextSecondary
                )
            }
        }

        // Online Updates section
        item {
            SectionHeader(icon = Icons.Rounded.CloudDownload, title = "Online Updates")
        }

        item {
            OnlineUpdatesCard(
                state = state,
                onCheckAppUpdates = onCheckAppUpdates,
                onDownloadAppUpdate = onDownloadAppUpdate,
                onInstallAppUpdate = onInstallAppUpdate,
                onUpdateDefinitions = onUpdateDefinitions,
                onSaveUpdateConfig = onSaveUpdateConfig,
                onUpdateAutoSyncConfig = onUpdateAutoSyncConfig
            )
        }

        // Quarantine section
        item {
            Spacer(Modifier.height(4.dp))
            SectionHeader(icon = Icons.Rounded.Lock, title = "Quarantine (${state.quarantineItems.size})")
        }

        if (state.quarantineItems.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = PgColors.Surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, PgColors.Border)
                ) {
                    Text(
                        text = "No isolated files. Flagged files moved to Quarantine are stripped of execute permissions and stored privately as .qtn payloads.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PgColors.TextSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(state.quarantineItems, key = { it.id }) { item ->
                QuarantineCard(
                    item = item,
                    onRestore = { onRestoreItem(item) },
                    onDelete = { onDeleteItem(item) }
                )
            }
        }

        // Engine & Settings section
        item {
            Spacer(Modifier.height(4.dp))
            SectionHeader(icon = Icons.Rounded.Tune, title = "Scanner Engine")
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = PgColors.Surface),
                border = BorderStroke(1.dp, PgColors.Border),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Definitions Version", style = MaterialTheme.typography.labelSmall, color = PgColors.TextMuted)
                            Text(state.signatureVersion, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = PgColors.Emerald)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Rules & Hashes", style = MaterialTheme.typography.labelSmall, color = PgColors.TextMuted)
                            Text("${state.signatureCount} active checks", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = PgColors.TextPrimary)
                        }
                    }

                    SettingToggleRow(
                        title = "Deep Archive / APK Inspection",
                        subtitle = "Inspect ZIP/APK entries for Zip-Slip, nested payloads, and suspicious markers.",
                        checked = state.settings.deepArchiveInspection,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(deepArchiveInspection = v) } }
                    )

                    SettingToggleRow(
                        title = "Strict Sideload Warnings",
                        subtitle = "Raise risk score for APKs downloaded or installed outside official app stores.",
                        checked = state.settings.strictSideloadWarnings,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(strictSideloadWarnings = v) } }
                    )

                    SettingToggleRow(
                        title = "Include Hidden Files",
                        subtitle = "Scan dotfiles and hidden folders inside scanned directories.",
                        checked = state.settings.includeHiddenFiles,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(includeHiddenFiles = v) } }
                    )

                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Max File Size", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = PgColors.TextPrimary)
                            Text("${state.settings.maxFileSizeMb} MB", style = MaterialTheme.typography.labelLarge, color = PgColors.Emerald, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = state.settings.maxFileSizeMb.toFloat(),
                            onValueChange = { mb -> onUpdateSettings { it.copy(maxFileSizeMb = mb.toInt()) } },
                            valueRange = 10f..250f,
                            steps = 23,
                            colors = SliderDefaults.colors(
                                thumbColor = PgColors.Emerald,
                                activeTrackColor = PgColors.Emerald
                            )
                        )
                    }
                }
            }
        }

        // Scan history section
        item {
            Spacer(Modifier.height(4.dp))
            SectionHeader(icon = Icons.Rounded.History, title = "Scan History (${state.scanHistory.size})")
        }

        if (state.scanHistory.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = PgColors.Surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, PgColors.Border)
                ) {
                    Text(
                        text = "Your completed file, folder, and app audits will appear here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PgColors.TextSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(state.scanHistory.take(15), key = { it.id }) { session ->
                HistoryRow(session)
            }
        }
    }
}

@Composable
private fun OnlineUpdatesCard(
    state: PocketGuardUiState,
    onCheckAppUpdates: () -> Unit,
    onDownloadAppUpdate: (AppReleaseManifest) -> Unit,
    onInstallAppUpdate: (String) -> Unit,
    onUpdateDefinitions: () -> Unit,
    onSaveUpdateConfig: (String, String) -> Unit,
    onUpdateAutoSyncConfig: ((UpdateConfig) -> UpdateConfig) -> Unit
) {
    var showSourceEditor by remember { mutableStateOf(false) }
    var repoDraft by remember(state.updateConfig.githubRepo) { mutableStateOf(state.updateConfig.githubRepo) }
    var feedDraft by remember(state.updateConfig.definitionsUrl) { mutableStateOf(state.updateConfig.definitionsUrl) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = PgColors.Surface),
        border = BorderStroke(1.dp, PgColors.Sky.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Prysm APK Guard v${state.currentVersionName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PgColors.TextPrimary
                    )
                    Text(
                        text = if (state.updateConfig.lastDefinitionsSyncMillis > 0L) {
                            "Defs synced: ${formatTimestamp(state.updateConfig.lastDefinitionsSyncMillis)}"
                        } else {
                            "Built-in definitions (sync anytime)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = PgColors.TextSecondary
                    )
                }
                TextButton(onClick = { showSourceEditor = !showSourceEditor }) {
                    Text(
                        text = if (showSourceEditor) "Hide Source" else "Source",
                        color = PgColors.Sky
                    )
                }
            }

            if (showSourceEditor) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = repoDraft,
                        onValueChange = { repoDraft = it },
                        label = { Text("GitHub Repo (owner/repo)") },
                        placeholder = { Text("username/Prysm-APK-Guard") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = feedDraft,
                        onValueChange = { feedDraft = it },
                        label = { Text("Custom signatures.json HTTPS URL (optional)") },
                        placeholder = { Text("https://.../signatures.json") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSaveUpdateConfig(repoDraft, feedDraft)
                            showSourceEditor = false
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PgColors.Sky,
                            contentColor = Color(0xFF042031)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Update Source", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onCheckAppUpdates,
                    enabled = state.appUpdateState !is AppUpdateState.Checking &&
                        state.appUpdateState !is AppUpdateState.Downloading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PgColors.Emerald,
                        contentColor = Color(0xFF032319)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Check App", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onUpdateDefinitions,
                    enabled = !state.isUpdatingDefinitions,
                    border = BorderStroke(1.dp, PgColors.Sky.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (state.isUpdatingDefinitions) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = PgColors.Sky
                        )
                    } else {
                        Icon(Icons.Rounded.Sync, contentDescription = null, tint = PgColors.Sky, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("Update Defs", color = PgColors.Sky, fontWeight = FontWeight.SemiBold)
                }
            }

            when (val u = state.appUpdateState) {
                AppUpdateState.Idle -> Unit
                AppUpdateState.Checking -> {
                    Text(
                        text = "Checking HTTPS release manifest...",
                        style = MaterialTheme.typography.bodySmall,
                        color = PgColors.TextSecondary
                    )
                }
                is AppUpdateState.UpToDate -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = PgColors.Emerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "You are on the latest version (v${u.currentVersionName}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = PgColors.Emerald
                        )
                    }
                }
                is AppUpdateState.UpdateAvailable -> {
                    Surface(
                        color = PgColors.EmeraldSoft,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, PgColors.Emerald.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Update available: v${u.manifest.versionName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = PgColors.Emerald
                            )
                            if (u.manifest.notes.isNotBlank()) {
                                Text(u.manifest.notes, style = MaterialTheme.typography.bodySmall, color = PgColors.TextPrimary)
                            }
                            Button(
                                onClick = { onDownloadAppUpdate(u.manifest) },
                                colors = ButtonDefaults.buttonColors(containerColor = PgColors.Emerald, contentColor = Color(0xFF032319)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Download & Verify APK", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                is AppUpdateState.Downloading -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Downloading v${u.manifest.versionName} (${formatBytes(u.bytesRead)}${if (u.totalBytes > 0) " / ${formatBytes(u.totalBytes)}" else ""})",
                            style = MaterialTheme.typography.bodySmall,
                            color = PgColors.TextPrimary
                        )
                        LinearProgressIndicator(
                            progress = { u.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = PgColors.Emerald,
                            trackColor = PgColors.Background,
                            strokeCap = StrokeCap.Round
                        )
                    }
                }
                is AppUpdateState.ReadyToInstall -> {
                    Surface(
                        color = PgColors.EmeraldSoft,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, PgColors.Emerald.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = PgColors.Emerald, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "v${u.manifest.versionName} verified (SHA-256 OK)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PgColors.Emerald
                                )
                            }
                            Button(
                                onClick = { onInstallAppUpdate(u.apkPath) },
                                colors = ButtonDefaults.buttonColors(containerColor = PgColors.Emerald, contentColor = Color(0xFF032319)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Install Update", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                is AppUpdateState.Error -> {
                    Text(
                        text = u.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = PgColors.Amber
                    )
                }
            }

            state.definitionsStatusMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = PgColors.TextSecondary
                )
            }

            HorizontalDivider(color = PgColors.Border.copy(alpha = 0.7f))

            SettingToggleRow(
                title = "Automatic Definition Updates",
                subtitle = "Periodically sync new threat hashes in the background (JobScheduler + on launch).",
                checked = state.updateConfig.autoUpdateDefinitions,
                onCheckedChange = { enabled ->
                    onUpdateAutoSyncConfig { it.copy(autoUpdateDefinitions = enabled) }
                }
            )

            if (state.updateConfig.autoUpdateDefinitions) {
                SettingToggleRow(
                    title = "Wi-Fi Only",
                    subtitle = "Wait for an unmetered Wi-Fi connection before syncing automatically.",
                    checked = state.updateConfig.autoUpdateWifiOnly,
                    onCheckedChange = { wifiOnly ->
                        onUpdateAutoSyncConfig { it.copy(autoUpdateWifiOnly = wifiOnly) }
                    }
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Sync Frequency",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = PgColors.TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val options = listOf(12 to "Every 12h", 24 to "Daily", 168 to "Weekly")
                        options.forEach { (hours, label) ->
                            FilterChip(
                                selected = state.updateConfig.autoUpdateIntervalHours == hours,
                                onClick = {
                                    onUpdateAutoSyncConfig { it.copy(autoUpdateIntervalHours = hours) }
                                },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PgColors.EmeraldSoft,
                                    selectedLabelColor = PgColors.Emerald,
                                    containerColor = PgColors.Background,
                                    labelColor = PgColors.TextSecondary
                                )
                            )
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
}

@Composable
private fun SectionHeader(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = PgColors.Emerald, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = PgColors.TextPrimary
        )
    }
}

@Composable
private fun QuarantineCard(
    item: QuarantineItem,
    onRestore: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = PgColors.Surface),
        border = BorderStroke(1.dp, PgColors.Amber.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.originalName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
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
                OutlinedButton(
                    onClick = onRestore,
                    border = BorderStroke(1.dp, PgColors.Border),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, tint = PgColors.Sky, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Restore", color = PgColors.TextPrimary)
                }
                OutlinedButton(
                    onClick = onDelete,
                    border = BorderStroke(1.dp, PgColors.Coral.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = PgColors.Coral, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete", color = PgColors.Coral)
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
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
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = PgColors.TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = PgColors.TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PgColors.Background,
                checkedTrackColor = PgColors.Emerald
            )
        )
    }
}

@Composable
private fun HistoryRow(session: ScanSession) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = PgColors.Surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, PgColors.Border)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.type,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = PgColors.TextPrimary
                )
                Text(
                    text = "${formatTimestamp(session.timestampMillis)} • ${session.itemsScanned} item(s) • ${(session.durationMillis / 1000.0).let { String.format("%.1fs", it) }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = PgColors.TextSecondary
                )
            }
            Text(
                text = if (session.threatsFound > 0) "${session.threatsFound} threat(s)" else "Clean",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (session.threatsFound > 0) PgColors.Coral else PgColors.Emerald
            )
        }
    }
}
