package com.pocketguard.antivirus.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import com.pocketguard.antivirus.model.AppRiskResult
import com.pocketguard.antivirus.model.Severity
import com.pocketguard.antivirus.scanner.AppPermissionAuditor
import com.pocketguard.antivirus.ui.PocketGuardUiState
import com.pocketguard.antivirus.ui.components.FindingDetailCard
import com.pocketguard.antivirus.ui.components.RiskArcIndicator
import com.pocketguard.antivirus.ui.components.RiskMeterBar
import com.pocketguard.antivirus.ui.components.ScanProgressCard
import com.pocketguard.antivirus.ui.components.SeverityBadge
import com.pocketguard.antivirus.ui.components.formatBytes
import com.pocketguard.antivirus.ui.theme.PgColors

private enum class AppFilter(val label: String) {
    ALL("All"),
    HIGH_RISK("High Risk"),
    WARNINGS("Warnings"),
    SIDELOADED("Sideloaded"),
    CLEAN("Clean")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppsScreen(
    state: PocketGuardUiState,
    onScanApps: () -> Unit,
    onCancelScan: () -> Unit,
    onSelectApp: (AppRiskResult?) -> Unit
) {
    var filter by remember { mutableStateOf(AppFilter.ALL) }
    val filtered = remember(state.appResults, filter) {
        when (filter) {
            AppFilter.ALL -> state.appResults
            AppFilter.HIGH_RISK -> state.appResults.filter { it.riskScore >= 60 }
            AppFilter.WARNINGS -> state.appResults.filter { it.riskScore in 15..59 }
            AppFilter.SIDELOADED -> state.appResults.filter { it.isSideloaded }
            AppFilter.CLEAN -> state.appResults.filter { it.severity == Severity.CLEAN }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Installed App Audit",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = PgColors.TextPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Inspects installed APK hashes, installer source, and dangerous permission combos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PgColors.TextSecondary
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onScanApps,
                    enabled = !state.progress.isScanning,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PgColors.Emerald,
                        contentColor = Color(0xFF032319)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Scan", fontWeight = FontWeight.Bold)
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
                AppFilter.entries.forEach { f ->
                    val count = when (f) {
                        AppFilter.ALL -> state.appResults.size
                        AppFilter.HIGH_RISK -> state.appResults.count { it.riskScore >= 60 }
                        AppFilter.WARNINGS -> state.appResults.count { it.riskScore in 15..59 }
                        AppFilter.SIDELOADED -> state.appResults.count { it.isSideloaded }
                        AppFilter.CLEAN -> state.appResults.count { it.severity == Severity.CLEAN }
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
                        Icon(Icons.Rounded.Apps, contentDescription = null, tint = PgColors.TextMuted, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (state.appResults.isEmpty()) "No app audit run yet" else "No apps match '${filter.label}'",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = PgColors.TextPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Tap Scan to audit installed user apps for risky permissions and sideloaded APKs.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PgColors.TextSecondary
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.packageName }) { app ->
                AppRiskRow(app = app, onClick = { onSelectApp(app) })
            }
        }
    }

    val selected = state.selectedAppResult
    if (selected != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { onSelectApp(null) },
            sheetState = sheetState,
            containerColor = PgColors.Surface
        ) {
            AppDetailSheet(app = selected)
        }
    }
}

@Composable
private fun AppRiskRow(app: AppRiskResult, onClick: () -> Unit) {
    val accent = PgColors.forSeverity(app.severity)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = PgColors.Surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (app.riskScore >= 60) accent.copy(alpha = 0.45f) else PgColors.Border
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(PgColors.softForSeverity(app.severity), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Apps, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = PgColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                val source = if (app.isSideloaded) "Sideloaded" else "Store"
                Text(
                    text = "$source • ${app.dangerousPermissions.size} sensitive perm(s) • v${app.versionName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = PgColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            SeverityBadge(severity = app.severity)
        }
    }
}

@Composable
private fun AppDetailSheet(app: AppRiskResult) {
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
            RiskArcIndicator(score = app.riskScore, severity = app.severity)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PgColors.TextPrimary
                )
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = PgColors.TextMuted
                )
                Spacer(Modifier.height(6.dp))
                SeverityBadge(severity = app.severity)
            }
        }

        RiskMeterBar(score = app.riskScore, severity = app.severity)

        Surface(
            color = PgColors.Background,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, PgColors.Border)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AppMetaRow("Version", app.versionName)
                AppMetaRow("APK Size", formatBytes(app.apkSizeBytes))
                AppMetaRow("Target SDK", "API ${app.targetSdk}")
                AppMetaRow("Installer", app.installerPackage ?: "Unknown / Manual APK")
                if (app.apkSha256.isNotBlank()) {
                    Text("APK SHA-256", style = MaterialTheme.typography.labelSmall, color = PgColors.TextMuted)
                    Text(
                        text = app.apkSha256,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = PgColors.TextPrimary
                    )
                }
            }
        }

        if (app.findings.isNotEmpty()) {
            Text(
                text = "Risk Findings (${app.findings.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = PgColors.TextPrimary
            )
            app.findings.forEach { FindingDetailCard(it) }
        } else {
            Surface(
                color = PgColors.EmeraldSoft,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, PgColors.Emerald.copy(alpha = 0.35f))
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = PgColors.Emerald)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "No known malicious APK hashes or high-risk permission clusters found.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PgColors.TextPrimary
                    )
                }
            }
        }

        if (app.dangerousPermissions.isNotEmpty()) {
            Text(
                text = "Sensitive Permissions (${app.dangerousPermissions.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = PgColors.TextPrimary
            )
            Surface(
                color = PgColors.Background,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, PgColors.Border)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    app.dangerousPermissions.forEach { perm ->
                        Column {
                            Text(
                                text = perm.removePrefix("android.permission."),
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = FontFamily.Monospace,
                                color = PgColors.Amber
                            )
                            Text(
                                text = AppPermissionAuditor.HIGH_RISK_PERMISSIONS[perm].orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = PgColors.TextSecondary
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.parse("package:${app.packageName}")
                    }
                    runCatching { context.startActivity(intent) }
                },
                border = BorderStroke(1.dp, PgColors.Border),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = null, tint = PgColors.TextPrimary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("App Info", color = PgColors.TextPrimary)
            }
            if (!app.isSystemApp) {
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_DELETE).apply {
                            data = Uri.parse("package:${app.packageName}")
                        }
                        runCatching { context.startActivity(intent) }
                    },
                    border = BorderStroke(1.dp, PgColors.Coral.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = PgColors.Coral, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Uninstall", color = PgColors.Coral, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun AppMetaRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = PgColors.TextMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = PgColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
