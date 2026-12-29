package com.pocketguard.antivirus.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketguard.antivirus.model.FileScanResult
import com.pocketguard.antivirus.model.Severity
import com.pocketguard.antivirus.ui.PocketGuardUiState
import com.pocketguard.antivirus.ui.components.FindingDetailCard
import com.pocketguard.antivirus.ui.components.GlassCard
import com.pocketguard.antivirus.ui.components.RiskArcIndicator
import com.pocketguard.antivirus.ui.components.RiskMeterBar
import com.pocketguard.antivirus.ui.components.ScanProgressCard
import com.pocketguard.antivirus.ui.components.SeverityBadge
import com.pocketguard.antivirus.ui.components.formatBytes
import com.pocketguard.antivirus.ui.theme.PgColors
import java.util.Locale

private enum class FileFilter(val label: String) {
    ALL("All"),
    THREATS("Threats"),
    WARNINGS("Warnings"),
    CLEAN("Clean")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilesScreen(
    state: PocketGuardUiState,
    onScanAllStorage: () -> Unit,
    onScanInternalStorage: () -> Unit,
    onScanSdCard: () -> Unit,
    onScanDownloads: () -> Unit,
    onPickFile: () -> Unit,
    onPickFolder: () -> Unit,
    onRunSelfTest: () -> Unit,
    onCancelScan: () -> Unit,
    onSelectResult: (FileScanResult?) -> Unit,
    onQuarantine: (FileScanResult) -> Unit,
    onDelete: (FileScanResult) -> Unit
) {
    var filter by remember { mutableStateOf(FileFilter.ALL) }
    val filtered = remember(state.fileResults, filter) {
        when (filter) {
            FileFilter.ALL -> state.fileResults
            FileFilter.THREATS -> state.fileResults.filter { it.isThreat }
            FileFilter.WARNINGS -> state.fileResults.filter { it.isSuspicious }
            FileFilter.CLEAN -> state.fileResults.filter { it.severity == Severity.CLEAN }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "File & Storage Scanner",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = PgColors.TextPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Separate Full, Internal, and SD Card scans with SHA-256 signatures, spoofing checks, heuristics & APK inspection.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PgColors.TextSecondary
                )
            }
        }

        if (state.hasDirectStorageAccess) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.pocketguard.antivirus.ui.components.GradientActionButton(
                        text = "Full Scan (Internal + SD Card)",
                        icon = Icons.Rounded.Download,
                        enabled = !state.progress.isScanning,
                        onClick = onScanAllStorage
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onScanInternalStorage,
                            enabled = !state.progress.isScanning,
                            border = BorderStroke(1.dp, PgColors.Emerald.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Internal Scan", color = PgColors.Emerald, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onScanSdCard,
                            enabled = !state.progress.isScanning,
                            border = BorderStroke(1.dp, PgColors.Violet.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("SD Card Scan", color = PgColors.Violet, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = if (state.hasDirectStorageAccess) onScanDownloads else onPickFolder,
                    enabled = !state.progress.isScanning,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PgColors.Emerald,
                        contentColor = Color(0xFF032319)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (state.hasDirectStorageAccess) Icons.Rounded.Download else Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (state.hasDirectStorageAccess) "Downloads" else "Folder", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onPickFile,
                    enabled = !state.progress.isScanning,
                    border = BorderStroke(1.dp, PgColors.Border),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.InsertDriveFile, contentDescription = null, tint = PgColors.Sky, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pick File", color = PgColors.TextPrimary)
                }
                OutlinedButton(
                    onClick = onRunSelfTest,
                    enabled = !state.progress.isScanning,
                    border = BorderStroke(1.dp, PgColors.Border),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.BugReport, contentDescription = "Self-Test", tint = PgColors.Coral, modifier = Modifier.size(18.dp))
                }
            }
        }

        if (state.progress.isScanning) {
            item {
                ScanProgressCard(progress = state.progress, onCancel = onCancelScan)
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FileFilter.entries.forEach { f ->
                    val count = when (f) {
                        FileFilter.ALL -> state.fileResults.size
                        FileFilter.THREATS -> state.fileResults.count { it.isThreat }
                        FileFilter.WARNINGS -> state.fileResults.count { it.isSuspicious }
                        FileFilter.CLEAN -> state.fileResults.count { it.severity == Severity.CLEAN }
                    }
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text("${f.label} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PgColors.EmeraldSoft,
                            selectedLabelColor = PgColors.Emerald,
                            containerColor = PgColors.Surface,
                            labelColor = PgColors.TextSecondary
                        )
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PgColors.Surface),
                    border = BorderStroke(1.dp, PgColors.Border),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = PgColors.TextMuted,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (state.fileResults.isEmpty()) {
                                "No files scanned yet"
                            } else {
                                "No files match '${filter.label}'"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = PgColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (state.fileResults.isEmpty()) {
                                "Scan Downloads, pick a file/folder, or tap the bug icon to run a safe EICAR self-test."
                            } else {
                                "Try selecting a different filter above."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = PgColors.TextSecondary
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { result ->
                FileResultRow(
                    result = result,
                    onClick = { onSelectResult(result) }
                )
            }
        }
    }

    val selected = state.selectedFileResult
    if (selected != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { onSelectResult(null) },
            sheetState = sheetState,
            containerColor = PgColors.Surface
        ) {
            FileDetailSheet(
                result = selected,
                onQuarantine = { onQuarantine(selected) },
                onDelete = { onDelete(selected) }
            )
        }
    }
}

@Composable
private fun FileResultRow(result: FileScanResult, onClick: () -> Unit) {
    val accent = PgColors.forSeverity(result.severity)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = PgColors.Surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (result.isThreat && !result.quarantined) accent.copy(alpha = 0.45f) else PgColors.Border
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(PgColors.softForSeverity(result.severity), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.InsertDriveFile,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = result.fileName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = PgColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                val summary = when {
                    result.quarantined -> "Quarantined in Vault"
                    result.skippedReason != null -> result.skippedReason
                    result.findings.isNotEmpty() -> result.findings.first().title
                    else -> "${result.detectedType.label} • ${formatBytes(result.sizeBytes)}"
                }
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (result.quarantined) PgColors.Amber else PgColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            SeverityBadge(severity = result.severity)
        }
    }
}

@Composable
private fun FileDetailSheet(
    result: FileScanResult,
    onQuarantine: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (result.skippedReason == null) {
                RiskArcIndicator(score = result.riskScore, severity = result.severity)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = result.fileName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PgColors.TextPrimary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = result.displayPath,
                    style = MaterialTheme.typography.bodySmall,
                    color = PgColors.TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                SeverityBadge(severity = result.severity)
            }
        }

        if (result.skippedReason != null) {
            Text(
                text = result.skippedReason,
                style = MaterialTheme.typography.bodyMedium,
                color = PgColors.Amber
            )
        } else {
            RiskMeterBar(score = result.riskScore, severity = result.severity)

            Surface(
                color = PgColors.Background,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, PgColors.Border)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoRow("Size", formatBytes(result.sizeBytes))
                    InfoRow("Detected Type", result.detectedType.label)
                    InfoRow("Extension", result.claimedExtension.ifBlank { "(none)" }.let { ".$it" })
                    InfoRow("Shannon Entropy", String.format(Locale.US, "%.2f / 8.00 bits", result.entropy))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("SHA-256", style = MaterialTheme.typography.labelSmall, color = PgColors.TextMuted)
                            Text(
                                text = result.sha256,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = PgColors.TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { copyText(context, "SHA-256", result.sha256) }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy hash", tint = PgColors.Sky, modifier = Modifier.size(18.dp))
                        }
                    }
                    if (result.md5.isNotBlank()) {
                        Text("MD5: ${result.md5}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = PgColors.TextMuted)
                    }
                }
            }
        }

        if (result.findings.isNotEmpty()) {
            Text(
                text = "Triggered Detections (${result.findings.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = PgColors.TextPrimary
            )
            result.findings.forEach { finding ->
                FindingDetailCard(finding = finding)
            }
        } else if (result.skippedReason == null) {
            Surface(
                color = PgColors.EmeraldSoft,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, PgColors.Emerald.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = PgColors.Emerald)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "No known malware signatures or suspicious heuristic signals were detected.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PgColors.TextPrimary
                    )
                }
            }
        }

        if (!result.quarantined && (result.filePath != null || result.contentUri != null)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (result.filePath != null) {
                    Button(
                        onClick = onQuarantine,
                        colors = ButtonDefaults.buttonColors(containerColor = PgColors.Amber, contentColor = Color(0xFF1F1602)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Quarantine", fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(
                    onClick = onDelete,
                    border = BorderStroke(1.dp, PgColors.Coral.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = PgColors.Coral, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete", color = PgColors.Coral, fontWeight = FontWeight.SemiBold)
                }
            }
        } else if (result.quarantined) {
            Text(
                text = "This file is isolated inside Prysm APK Guard's Vault. Manage it from the Vault tab.",
                style = MaterialTheme.typography.bodySmall,
                color = PgColors.Amber
            )
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = PgColors.TextMuted)
        Text(text = value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = PgColors.TextPrimary)
    }
}

private fun copyText(context: Context, label: String, text: String) {
    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cb.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
}
