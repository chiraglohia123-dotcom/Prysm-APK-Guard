package com.pocketguard.antivirus

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pocketguard.antivirus.model.DashboardTab
import com.pocketguard.antivirus.ui.PocketGuardViewModel
import com.pocketguard.antivirus.ui.components.BannerAlert
import com.pocketguard.antivirus.ui.components.FuturisticBackdrop
import com.pocketguard.antivirus.ui.screens.AppsScreen
import com.pocketguard.antivirus.ui.screens.FilesScreen
import com.pocketguard.antivirus.ui.screens.ShieldScreen
import com.pocketguard.antivirus.ui.screens.ToolsScreen
import com.pocketguard.antivirus.ui.screens.VaultScreen
import com.pocketguard.antivirus.ui.theme.PgColors
import com.pocketguard.antivirus.ui.theme.PocketGuardTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PocketGuardTheme {
                PocketGuardApp()
            }
        }
    }
}

@Composable
fun PocketGuardApp(vm: PocketGuardViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshPermissions()
                vm.refreshAutoSyncState()
                vm.refreshTelemetry()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val pickFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) vm.scanSingleUri(uri)
    }

    val pickFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri: Uri? ->
        if (treeUri != null) vm.scanFolderUri(treeUri)
    }

    val legacyStoragePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        vm.refreshPermissions()
        vm.refreshTelemetry()
    }

    val requestStorageAccess: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            val fallback = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
            runCatching { context.startActivity(intent) }
                .onFailure { runCatching { context.startActivity(fallback) } }
        } else {
            legacyStoragePermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    FuturisticBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            val banner = state.bannerMessage
            if (banner != null) {
                BannerAlert(
                    message = banner,
                    onDismiss = vm::dismissBanner,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(bottom = 86.dp)
            ) {
                AnimatedContent(
                    targetState = state.activeTab,
                    transitionSpec = {
                        fadeIn(tween(210)) togetherWith fadeOut(tween(170))
                    },
                    label = "tabContent"
                ) { tab ->
                    when (tab) {
                        DashboardTab.SHIELD -> ShieldScreen(
                            state = state,
                            onScanAllStorage = { vm.scanAllStorage(true) },
                            onScanInternalStorage = { vm.scanInternalStorage(true) },
                            onScanSdCard = {
                                if (!vm.scanSdCard(true)) {
                                    pickFolderLauncher.launch(null)
                                }
                            },
                            onScanDownloads = { vm.scanDownloads(true) },
                            onPickFile = { pickFileLauncher.launch(arrayOf("*/*")) },
                            onPickFolder = { pickFolderLauncher.launch(null) },
                            onScanApps = { vm.scanInstalledApps(true) },
                            onRunSelfTest = vm::runSelfTest,
                            onClearCache = vm::clearCache,
                            onCleanRam = vm::cleanRam,
                            onRequestStorageAccess = requestStorageAccess,
                            onCancelScan = vm::cancelScan,
                            onNavigate = vm::selectTab
                        )

                        DashboardTab.FILES -> FilesScreen(
                            state = state,
                            onScanAllStorage = { vm.scanAllStorage(false) },
                            onScanInternalStorage = { vm.scanInternalStorage(false) },
                            onScanSdCard = {
                                if (!vm.scanSdCard(false)) {
                                    pickFolderLauncher.launch(null)
                                }
                            },
                            onScanDownloads = { vm.scanDownloads(false) },
                            onPickFile = { pickFileLauncher.launch(arrayOf("*/*")) },
                            onPickFolder = { pickFolderLauncher.launch(null) },
                            onRunSelfTest = vm::runSelfTest,
                            onCancelScan = vm::cancelScan,
                            onSelectResult = vm::selectFileDetail,
                            onQuarantine = vm::quarantineFile,
                            onDelete = vm::deleteDirectFile
                        )

                        DashboardTab.APPS -> AppsScreen(
                            state = state,
                            onScanApps = { vm.scanInstalledApps(false) },
                            onCancelScan = vm::cancelScan,
                            onSelectApp = vm::selectAppDetail
                        )

                        DashboardTab.TOOLS -> ToolsScreen(
                            state = state,
                            onClearCache = vm::clearCache,
                            onCleanRam = vm::cleanRam,
                            onRefreshTelemetry = vm::refreshTelemetry,
                            onScanJunk = vm::scanJunkFiles,
                            onDeleteJunk = vm::deleteJunkFile,
                            onRunSecurityAudit = vm::runDeviceSecurityAudit,
                            onScanUrl = vm::checkUrl
                        )

                        DashboardTab.VAULT -> VaultScreen(
                            state = state,
                            onRestoreItem = vm::restoreQuarantineItem,
                            onDeleteItem = vm::deleteQuarantineItem,
                            onUpdateSettings = vm::updateSettings,
                            onCheckAppUpdates = vm::checkForAppUpdates,
                            onDownloadAppUpdate = vm::downloadAppUpdate,
                            onInstallAppUpdate = vm::installDownloadedUpdate,
                            onUpdateDefinitions = { vm.updateDefinitions(false) },
                            onSaveUpdateConfig = vm::saveUpdateConfig,
                            onUpdateAutoSyncConfig = vm::updateAutoSyncConfig
                        )
                    }
                }
            }
        }

        FloatingPrismNavBar(
            activeTab = state.activeTab,
            fileThreatCount = state.activeFileThreats,
            highRiskAppCount = state.highRiskApps,
            quarantineCount = state.quarantineItems.size,
            onSelectTab = vm::selectTab,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun FloatingPrismNavBar(
    activeTab: DashboardTab,
    fileThreatCount: Int,
    highRiskAppCount: Int,
    quarantineCount: Int,
    onSelectTab: (DashboardTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(999.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.36f),
                        PgColors.Sky.copy(alpha = 0.18f),
                        PgColors.Violet.copy(alpha = 0.25f)
                    )
                ),
                shape = shape
            ),
        color = PgColors.SurfaceGlass,
        shape = shape,
        shadowElevation = 24.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DashboardTab.entries.forEach { tab ->
                val selected = tab == activeTab
                val icon = when (tab) {
                    DashboardTab.SHIELD -> Icons.Rounded.Shield
                    DashboardTab.FILES -> Icons.Rounded.Folder
                    DashboardTab.APPS -> Icons.Rounded.Apps
                    DashboardTab.TOOLS -> Icons.Rounded.Memory
                    DashboardTab.VAULT -> Icons.Rounded.Lock
                }
                val dotColor = when (tab) {
                    DashboardTab.FILES -> if (fileThreatCount > 0) PgColors.Coral else null
                    DashboardTab.APPS -> if (highRiskAppCount > 0) PgColors.Coral else null
                    DashboardTab.VAULT -> if (quarantineCount > 0) PgColors.Amber else null
                    else -> null
                }
                val tint by animateColorAsState(
                    targetValue = if (selected) PgColors.Sky else PgColors.TextMuted,
                    animationSpec = tween(260),
                    label = "navTint"
                )
                val pillBg by animateColorAsState(
                    targetValue = if (selected) Color.White.copy(alpha = 0.15f) else Color.Transparent,
                    animationSpec = tween(260),
                    label = "navPill"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(pillBg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectTab(tab) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.label,
                                tint = tint,
                                modifier = Modifier.size(21.dp)
                            )
                            if (dotColor != null) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .align(Alignment.TopEnd)
                                        .background(dotColor, CircleShape)
                                        .border(1.dp, PgColors.Surface, CircleShape)
                                )
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = tint,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
