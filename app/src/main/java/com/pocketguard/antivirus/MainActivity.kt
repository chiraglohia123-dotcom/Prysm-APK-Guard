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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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

    Scaffold(
        containerColor = PgColors.Background,
        bottomBar = {
            NavigationBar(containerColor = PgColors.Surface) {
                DashboardTab.entries.forEach { tab ->
                    val icon = when (tab) {
                        DashboardTab.SHIELD -> Icons.Rounded.Shield
                        DashboardTab.FILES -> Icons.Rounded.Folder
                        DashboardTab.APPS -> Icons.Rounded.Apps
                        DashboardTab.VAULT -> Icons.Rounded.Lock
                    }
                    NavigationBarItem(
                        selected = state.activeTab == tab,
                        onClick = { vm.selectTab(tab) },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = PgColors.Emerald,
                            selectedTextColor = PgColors.Emerald,
                            indicatorColor = PgColors.EmeraldSoft,
                            unselectedIconColor = PgColors.TextMuted,
                            unselectedTextColor = PgColors.TextMuted
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val banner = state.bannerMessage
            if (banner != null) {
                BannerAlert(
                    message = banner,
                    onDismiss = vm::dismissBanner,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                when (state.activeTab) {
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
                        onUpdateDefinitions = vm::updateDefinitions,
                        onSaveUpdateConfig = vm::saveUpdateConfig
                    )
                }
            }
        }
    }
}
