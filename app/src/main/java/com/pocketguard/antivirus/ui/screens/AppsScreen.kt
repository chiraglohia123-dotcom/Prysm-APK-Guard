package com.pocketguard.antivirus.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.pocketguard.antivirus.model.AppRiskResult
import com.pocketguard.antivirus.model.Severity
import com.pocketguard.antivirus.scanner.AppPermissionAuditor
import com.pocketguard.antivirus.ui.PocketGuardUiState
import com.pocketguard.antivirus.ui.components.FindingDetailCard
import com.pocketguard.antivirus.ui.components.GlassCard
import com.pocketguard.antivirus.ui.components.GradientActionButton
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

private enum class AppSort(val label: String) {
    RISK("Risk"),
    NAME("Name"),
    SIZE("Size"),
    PERMS("Perms")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppsScreen(
    state: PocketGuardUiState,
    onScanApps: () -> Unit,
    onCancelScan: () -> Unit,
    onSelectApp: (AppRiskResult?) -> Unit
) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf(AppFilter.ALL) }
    var sort by remember { mutableStateOf(AppSort.RISK) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    val totalCount = state.appResults.size
    val highCount = remember(state.appResults) { state.appResults.count { it.riskScore >= 60 } }
    val warnCount = remember(state.appResults) { state.appResults.count { it.riskScore in 15..59 } }
    val sideCount = remember(state.appResults) { state.appResults.count { it.isSideloaded } }
    val cleanCount = remember(state.appResults) { state.appResults.count { it.severity == Severity.CLEAN } }

    val filtered = remember(state.appResults, filter, sort, query) {
        val q = query.trim().lowercase()
        val base = when (filter) {
            AppFilter.ALL -> state.appResults
            AppFilter.HIGH_RISK -> state.appResults.filter { it.riskScore >= 60 }
            AppFilter.WARNINGS -> state.appResults.filter { it.riskScore in 15..59 }
            AppFilter.SIDELOADED -> state.appResults.filter { it.isSideloaded }
            AppFilter.CLEAN -> state.appResults.filter { it.severity == Severity.CLEAN }
        }.let { list ->
            if (q.isEmpty()) list
            else list.filter {
                it.appName.lowercase().contains(q) || it.packageName.lowercase().contains(q)
            }
        }
        when (sort) {
            AppSort.RISK -> base.sortedWith(compareByDescending<AppRiskResult> { it.riskScore }.thenBy { it.appName.lowercase() })
            AppSort.NAME -> base.sortedBy { it.appName.lowercase() }
            AppSort.SIZE -> base.sortedByDescending { it.apkSizeBytes }
            AppSort.PERMS -> base.sortedWith(compareByDescending<AppRiskResult> { it.dangerousPermissions.size }.thenByDescending { it.riskScore })
        }
    }

    val openAppSettings: (AppRiskResult) -> Unit = { app ->
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${app.packageName}")
        }
        runCatching { context.startActivity(intent) }
    }

    val uninstallApp: (AppRiskResult) -> Unit = { app ->
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:${app.packageName}")
        }
        runCatching { context.startActivity(intent) }
    }

    val launchApp: (AppRiskResult) -> Unit = { app ->
        runCatching {
            val launch = context.packageManager.getLaunchIntentForPackage(app.packageName)
            if (launch != null) context.startActivity(launch)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header with crisp full-pill Scan Apps button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "Apps",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = PgColors.TextPrimary
                    )
                    Text(
                        text = "View details, edit permissions & manage installed apps",
                        style = MaterialTheme.typography.bodySmall,
                        color = PgColors.TextSecondary,
                        maxLines = 2
                    )
                }
                GradientActionButton(
                    text = if (state.progress.isScanning) "Scanning" else "Scan Apps",
                    icon = Icons.Rounded.Refresh,
                    enabled = !state.progress.isScanning,
                    modifier = Modifier.width(136.dp).height(46.dp),
                    onClick = onScanApps
                )
            }
        }

        // Tappable Liquid Glass Summary Strip
        item {
            GlassCard(cornerRadius = 22.dp, borderColor = Color.White.copy(alpha = 0.22f)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppSummaryStat(
                        value = "$totalCount",
                        label = "TOTAL",
                        accent = PgColors.Sky,
                        selected = filter == AppFilter.ALL,
                        modifier = Modifier.weight(1f),
                        onClick = { filter = AppFilter.ALL }
                    )
                    AppSummaryStat(
                        value = "$highCount",
                        label = "HIGH",
                        accent = PgColors.Coral,
                        selected = filter == AppFilter.HIGH_RISK,
                        modifier = Modifier.weight(1f),
                        onClick = { filter = AppFilter.HIGH_RISK }
                    )
                    AppSummaryStat(
                        value = "$warnCount",
                        label = "WARN",
                        accent = PgColors.Amber,
                        selected = filter == AppFilter.WARNINGS,
                        modifier = Modifier.weight(1f),
                        onClick = { filter = AppFilter.WARNINGS }
                    )
                    AppSummaryStat(
                        value = "$sideCount",
                        label = "SIDELOAD",
                        accent = PgColors.Violet,
                        selected = filter == AppFilter.SIDELOADED,
                        modifier = Modifier.weight(1f),
                        onClick = { filter = AppFilter.SIDELOADED }
                    )
                }
            }
        }

        if (state.progress.isScanning) {
            item {
                ScanProgressCard(progress = state.progress, onCancel = onCancelScan)
            }
        }

        // Search Bar + Sort Dropdown
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search app or package...", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = PgColors.Sky, modifier = Modifier.size(19.dp))
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = PgColors.TextSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PgColors.Sky.copy(alpha = 0.75f),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                        focusedContainerColor = Color(0x280E1B33),
                        unfocusedContainerColor = Color(0x220E1B33),
                        focusedTextColor = PgColors.TextPrimary,
                        unfocusedTextColor = PgColors.TextPrimary,
                        focusedPlaceholderColor = PgColors.TextMuted,
                        unfocusedPlaceholderColor = PgColors.TextMuted,
                        cursorColor = PgColors.Sky
                    ),
                    modifier = Modifier.weight(1f)
                )

                Box {
                    Surface(
                        modifier = Modifier
                            .height(52.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { sortMenuExpanded = true },
                        color = Color(0x28162647),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, PgColors.Violet.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Sort,
                                contentDescription = "Sort apps",
                                tint = PgColors.Violet,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = sort.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = PgColors.TextPrimary
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false },
                        containerColor = Color(0xEE0B162C)
                    ) {
                        AppSort.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Sort by ${option.label}",
                                        color = if (option == sort) PgColors.Sky else PgColors.TextPrimary,
                                        fontWeight = if (option == sort) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                trailingIcon = {
                                    if (option == sort) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = PgColors.Sky, modifier = Modifier.size(16.dp))
                                    }
                                },
                                onClick = {
                                    sort = option
                                    sortMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        // Full-pill Filter Capsules
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppFilter.entries.forEach { f ->
                    val count = when (f) {
                        AppFilter.ALL -> totalCount
                        AppFilter.HIGH_RISK -> highCount
                        AppFilter.WARNINGS -> warnCount
                        AppFilter.SIDELOADED -> sideCount
                        AppFilter.CLEAN -> cleanCount
                    }
                    val selected = filter == f
                    val chipAccent = when (f) {
                        AppFilter.HIGH_RISK -> PgColors.Coral
                        AppFilter.WARNINGS -> PgColors.Amber
                        AppFilter.SIDELOADED -> PgColors.Violet
                        AppFilter.CLEAN -> PgColors.Emerald
                        AppFilter.ALL -> PgColors.Sky
                    }
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { filter = f },
                        color = if (selected) chipAccent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selected) chipAccent.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.12f)
                        )
                    ) {
                        Text(
                            text = "${f.label} ($count)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) chipAccent else PgColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                GlassCard(cornerRadius = 24.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Rounded.Apps,
                            contentDescription = null,
                            tint = PgColors.TextMuted,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = when {
                                state.appResults.isEmpty() -> "No app audit run yet"
                                query.isNotBlank() -> "No apps matching \"$query\""
                                else -> "No apps match '${filter.label}'"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PgColors.TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (state.appResults.isEmpty()) {
                                "Tap Scan Apps above to audit installed apps, permissions, and sideloaded APKs."
                            } else {
                                "Try clearing your search or switching filter tabs."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = PgColors.TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.packageName }) { app ->
                AppRiskGlassCard(
                    app = app,
                    onView = { onSelectApp(app) },
                    onEditInfo = { openAppSettings(app) },
                    onUninstall = { uninstallApp(app) }
                )
            }
        }
    }

    val selected = state.selectedAppResult
    if (selected != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { onSelectApp(null) },
            sheetState = sheetState,
            containerColor = Color(0xF20A152B),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            AppDetailSheet(
                app = selected,
                onOpenApp = { launchApp(selected) },
                onEditInfo = { openAppSettings(selected) },
                onUninstall = { uninstallApp(selected) }
            )
        }
    }
}

@Composable
private fun AppSummaryStat(
    value: String,
    label: String,
    accent: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) accent.copy(alpha = 0.16f) else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (selected) accent.copy(alpha = 0.50f) else Color.Transparent,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = accent
        )
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) PgColors.TextPrimary else PgColors.TextMuted,
            letterSpacing = 0.6.sp
        )
    }
}

@Composable
private fun AppIconView(
    packageName: String,
    fallbackTint: Color,
    sizeDp: Int = 46
) {
    val context = LocalContext.current
    val bitmap: ImageBitmap? = remember(packageName) {
        runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            drawable.toBitmap(width = 96, height = 96).asImageBitmap()
        }.getOrNull()
    }
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(fallbackTint.copy(alpha = 0.14f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = null,
                tint = fallbackTint,
                modifier = Modifier.size((sizeDp * 0.52f).dp)
            )
        }
    }
}

@Composable
private fun AppRiskGlassCard(
    app: AppRiskResult,
    onView: () -> Unit,
    onEditInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    val accent = PgColors.forSeverity(app.severity)
    val sourceLabel = if (app.isSideloaded) "SIDELOADED" else "STORE"
    val sourceColor = if (app.isSideloaded) PgColors.Amber else PgColors.Emerald

    GlassCard(
        cornerRadius = 22.dp,
        borderColor = if (app.riskScore >= 60) accent.copy(alpha = 0.55f) else PgColors.Border,
        modifier = Modifier.clickable(onClick = onView)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top App Info Row with real app icon & clear status
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIconView(packageName = app.packageName, fallbackTint = accent, sizeDp = 46)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.appName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PgColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = sourceColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(0.8.dp, sourceColor.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = sourceLabel,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = sourceColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = "${app.dangerousPermissions.size} perm(s) • ${formatBytes(app.apkSizeBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PgColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    SeverityBadge(severity = app.severity)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "Risk ${app.riskScore}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            // Always-visible, clear, easy-to-tap action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppActionPillButton(
                    text = "View",
                    icon = Icons.Rounded.Visibility,
                    accent = PgColors.Sky,
                    modifier = Modifier.weight(1f),
                    onClick = onView
                )
                AppActionPillButton(
                    text = "Edit / Info",
                    icon = Icons.Rounded.Tune,
                    accent = PgColors.Violet,
                    modifier = Modifier.weight(1.15f),
                    onClick = onEditInfo
                )
                if (!app.isSystemApp) {
                    AppActionPillButton(
                        text = "Remove",
                        icon = Icons.Rounded.DeleteOutline,
                        accent = PgColors.Coral,
                        modifier = Modifier.weight(1f),
                        onClick = onUninstall
                    )
                }
            }
        }
    }
}

@Composable
private fun AppActionPillButton(
    text: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(shape)
            .background(accent.copy(alpha = 0.14f))
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    listOf(Color.White.copy(alpha = 0.24f), accent.copy(alpha = 0.58f))
                ),
                shape = shape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AppDetailSheet(
    app: AppRiskResult,
    onOpenApp: () -> Unit,
    onEditInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var copiedHash by remember(app.apkSha256) { mutableStateOf(false) }
    val isLaunchable = remember(app.packageName) {
        runCatching { context.packageManager.getLaunchIntentForPackage(app.packageName) != null }.getOrDefault(false)
    }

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
            AppIconView(
                packageName = app.packageName,
                fallbackTint = PgColors.forSeverity(app.severity),
                sizeDp = 56
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = PgColors.TextPrimary
                )
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = PgColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(5.dp))
                SeverityBadge(severity = app.severity)
            }
            RiskArcIndicator(score = app.riskScore, severity = app.severity, modifier = Modifier.size(62.dp))
        }

        // Clear editable action buttons near the top of the sheet
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isLaunchable) {
                AppActionPillButton(
                    text = "Open App",
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    accent = PgColors.Emerald,
                    modifier = Modifier.weight(1f).height(44.dp),
                    onClick = onOpenApp
                )
            }
            AppActionPillButton(
                text = "Edit / Perms",
                icon = Icons.Rounded.Tune,
                accent = PgColors.Violet,
                modifier = Modifier.weight(1.1f).height(44.dp),
                onClick = onEditInfo
            )
            if (!app.isSystemApp) {
                AppActionPillButton(
                    text = "Uninstall",
                    icon = Icons.Rounded.DeleteOutline,
                    accent = PgColors.Coral,
                    modifier = Modifier.weight(1f).height(44.dp),
                    onClick = onUninstall
                )
            }
        }

        RiskMeterBar(score = app.riskScore, severity = app.severity)

        Surface(
            color = Color.White.copy(alpha = 0.045f),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AppMetaRow("Version", app.versionName)
                AppMetaRow("APK Size", formatBytes(app.apkSizeBytes))
                AppMetaRow("Target SDK", "API ${app.targetSdk}")
                AppMetaRow("Installer", app.installerPackage ?: "Unknown / Manual APK")
                if (app.apkSha256.isNotBlank()) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("APK SHA-256", style = MaterialTheme.typography.labelSmall, color = PgColors.TextMuted)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(PgColors.SkySoft)
                                .clickable {
                                    clipboard.setText(AnnotatedString(app.apkSha256))
                                    copiedHash = true
                                }
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (copiedHash) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                contentDescription = "Copy SHA-256",
                                tint = if (copiedHash) PgColors.Emerald else PgColors.Sky,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (copiedHash) "Copied" else "Copy",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (copiedHash) PgColors.Emerald else PgColors.Sky
                            )
                        }
                    }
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
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, PgColors.Emerald.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
                color = Color.White.copy(alpha = 0.045f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
