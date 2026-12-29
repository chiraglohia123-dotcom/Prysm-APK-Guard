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
import com.pocketguard.antivirus.ui.screens.AppsScreen
import com.pocketguard.antivirus.ui.screens.FilesScreen
import com.pocketguard.antivirus.ui.screens.ShieldScreen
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A1224), PgColors.Background, PgColors.Background)
                )
            )
    ) {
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
                        fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                    },
                    label = "tabContent"
                ) { tab ->
                    when (tab) {
                        DashboardTab.SHIELD -> ShieldScreen(
                            state = state,
                            onScanDownloads = { vm.scanDownloads(true) },
                            onPickFile = { pickFileLauncher.launch(arrayOf("*/*")) },
                            onPickFolder = { pickFolderLauncher.launch(null) },
                            onScanApps = { vm.scanInstalledApps(true) },
                            onRunSelfTest = vm::runSelfTest,
                            onRequestStorageAccess = requestStorageAccess,
                            onCancelScan = vm::cancelScan,
                            onNavigate = vm::selectTab
                        )

                        DashboardTab.FILES -> FilesScreen(
                            state = state,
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

        // Sleek floating glassmorphic pill navigation bar
        FloatingPrismNavBar(
            activeTab = state.activeTab,
            fileThreatCount = state.activeFileThreats,
            highRiskAppCount = state.highRiskApps,
            quarantineCount = state.quarantineItems.size,
            onSelectTab = vm::selectTab,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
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
    val shape = RoundedCornerShape(28.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.14f), PgColors.Border.copy(alpha = 0.6f))
                ),
                shape = shape
            ),
        color = PgColors.SurfaceGlass,
        shape = shape,
        shadowElevation = 18.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DashboardTab.entries.forEach { tab ->
                val selected = tab == activeTab
                val icon = when (tab) {
                    DashboardTab.SHIELD -> Icons.Rounded.Shield
                    DashboardTab.FILES -> Icons.Rounded.Folder
                    DashboardTab.APPS -> Icons.Rounded.Apps
                    DashboardTab.VAULT -> Icons.Rounded.Lock
                }
                val dotColor = when (tab) {
                    DashboardTab.FILES -> if (fileThreatCount > 0) PgColors.Coral else null
                    DashboardTab.APPS -> if (highRiskAppCount > 0) PgColors.Coral else null
                    DashboardTab.VAULT -> if (quarantineCount > 0) PgColors.Amber else null
                    else -> null
                }
                val tint by animateColorAsState(
                    targetValue = if (selected) PgColors.Emerald else PgColors.TextMuted,
                    animationSpec = tween(220),
                    label = "navTint"
                )
                val pillBg by animateColorAsState(
                    targetValue = if (selected) PgColors.Emerald.copy(alpha = 0.16f) else Color.Transparent,
                    animationSpec = tween(220),
                    label = "navPill"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(20.dp))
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
                                modifier = Modifier.size(22.dp)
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
