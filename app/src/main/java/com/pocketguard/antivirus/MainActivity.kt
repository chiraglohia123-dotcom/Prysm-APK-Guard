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
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt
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

    // Launch Android's official uninstall confirmation dialog when user confirmed quick removal
    val pendingPkg = state.pendingUninstallPackage
    LaunchedEffect(pendingPkg) {
        if (pendingPkg != null) {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.parse("package:$pendingPkg")
            }
            runCatching { context.startActivity(intent) }
            vm.consumePendingUninstall()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.onAppResumed()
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
                            onQuickRemoveClick = vm::openQuickRemoveDialog,
                            onConfirmQuickRemove = vm::confirmQuickRemove,
                            onDismissQuickRemove = vm::dismissQuickRemoveDialog,
                            onContinueUninstallQueue = vm::launchNextQueuedUninstall,
                            onSkipUninstallQueue = vm::clearUninstallQueue,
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
                            onScanApps = { vm.scanInstalledApps(false) },
                            onRunSelfTest = vm::runSelfTest,
                            onClearCache = vm::clearCache,
                            onCleanRam = vm::cleanRam,
                            onRequestStorageAccess = requestStorageAccess,
                            onCancelScan = vm::cancelScan,
                            onCheckAppUpdates = vm::checkForAppUpdates,
                            onUpdateDefinitions = { vm.updateDefinitions(false) },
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
                            onClearHistory = vm::clearScanHistory,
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
    val tabs = DashboardTab.entries
    val activeIndex = tabs.indexOf(activeTab).coerceAtLeast(0)
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var isDragging by remember { mutableStateOf(false) }
    var dragIndexFloat by remember { mutableFloatStateOf(activeIndex.toFloat()) }
    var lastHapticIndex by remember { mutableIntStateOf(activeIndex) }

    val targetIndex = if (isDragging) dragIndexFloat else activeIndex.toFloat()
    val animatedIndex by animateFloatAsState(
        targetValue = targetIndex,
        animationSpec = if (isDragging) {
            spring(stiffness = 1500f, dampingRatio = Spring.DampingRatioNoBouncy)
        } else {
            spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.72f)
        },
        label = "slidingPillIndex"
    )
    val dragFactor by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = 0.62f),
        label = "slidingDragFactor"
    )
    val dockShape = RoundedCornerShape(999.dp)

    // Non-clipping outer Box so the crystal-clear magnifying lens lifts freely beyond the dock pill
    Box(modifier = modifier.fillMaxWidth()) {
        // Frosted dock pill background
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.36f),
                            PgColors.Sky.copy(alpha = 0.16f),
                            PgColors.Violet.copy(alpha = 0.24f)
                        )
                    ),
                    shape = dockShape
                ),
            color = PgColors.SurfaceGlass,
            shape = dockShape,
            shadowElevation = 26.dp
        ) {}

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            val tabWidthDp = maxWidth / tabs.size
            val tabWidthPx = with(density) { tabWidthDp.toPx() }
            val maxIdx = (tabs.size - 1).toFloat()

            // Crystal-clear convex Liquid Glass magnifying loupe (lifts & swells while sliding!)
            val lensScaleX = 1.0f + (0.26f * dragFactor)
            val lensScaleY = 1.0f + (0.32f * dragFactor)
            val lensLiftY = with(density) { (-3.5.dp).toPx() * dragFactor }
            val lensShape = RoundedCornerShape(999.dp)

            Box(
                modifier = Modifier
                    .offset { IntOffset((animatedIndex * tabWidthPx).roundToInt(), 0) }
                    .width(tabWidthDp)
                    .height(54.dp)
                    .graphicsLayer {
                        scaleX = lensScaleX
                        scaleY = lensScaleY
                        translationY = lensLiftY
                        shadowElevation = (6.dp.toPx() + 18.dp.toPx() * dragFactor)
                        shape = lensShape
                        clip = true
                    }
                    // Crystal-clear transparent interior so the magnified icon stays razor sharp
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.24f + 0.08f * dragFactor),
                                Color.White.copy(alpha = 0.09f),
                                PgColors.Sky.copy(alpha = 0.08f + 0.06f * dragFactor),
                                PgColors.Violet.copy(alpha = 0.06f * dragFactor)
                            )
                        )
                    )
                    // High-contrast refractive glass edge rim
                    .border(
                        width = (1.dp + 0.6.dp * dragFactor),
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.48f + 0.42f * dragFactor),
                                PgColors.Sky.copy(alpha = 0.24f + 0.34f * dragFactor),
                                Color.White.copy(alpha = 0.14f + 0.22f * dragFactor),
                                PgColors.Violet.copy(alpha = 0.18f + 0.28f * dragFactor)
                            )
                        ),
                        shape = lensShape
                    )
            ) {
                // Curved upper convex glass specular reflection highlight
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(20.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.26f + 0.18f * dragFactor),
                                    Color.Transparent
                                )
                            )
                        )
                )
                // Subtle lower chromatic caustic bounce inside the clear lens
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    PgColors.Sky.copy(alpha = 0.12f + 0.16f * dragFactor)
                                )
                            )
                        )
                )
            }

            // Tab Icons & Labels + touch-drag scrubbing across the entire bar (unclipped for magnification!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(tabs.size, tabWidthPx) {
                        if (tabWidthPx <= 0f) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragStart = { startOffset ->
                                isDragging = true
                                val idx = (startOffset.x / tabWidthPx - 0.5f).coerceIn(0f, maxIdx)
                                dragIndexFloat = idx
                                lastHapticIndex = idx.roundToInt()
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val idx = (change.position.x / tabWidthPx - 0.5f).coerceIn(0f, maxIdx)
                                dragIndexFloat = idx
                                val rounded = idx.roundToInt().coerceIn(0, tabs.lastIndex)
                                if (rounded != lastHapticIndex) {
                                    lastHapticIndex = rounded
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTab(tabs[rounded])
                                }
                            },
                            onDragEnd = {
                                val target = dragIndexFloat.roundToInt().coerceIn(0, tabs.lastIndex)
                                isDragging = false
                                onSelectTab(tabs[target])
                            },
                            onDragCancel = {
                                isDragging = false
                            }
                        )
                    },
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { index, tab ->
                    // Smooth wave proximity so the lens magnifies the active icon + gently lifts neighbors
                    val dist = abs(animatedIndex - index)
                    val prox = (1f - dist * 0.85f).coerceIn(0f, 1f)
                    val isHighlighted = dist < 0.5f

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
                        targetValue = when {
                            isHighlighted && isDragging -> Color.White
                            isHighlighted -> PgColors.Sky
                            else -> PgColors.TextMuted
                        },
                        animationSpec = tween(140),
                        label = "navTint"
                    )
                    // Real convex glass magnification (up to 1.37x directly under the sliding loupe!)
                    val itemScale = 1.0f + (0.09f * prox) + (0.28f * prox * prox * dragFactor)
                    val itemLiftY = with(density) { (-4.5.dp).toPx() * prox * prox * dragFactor }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    if (tab != activeTab) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectTab(tab)
                                    }
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.graphicsLayer {
                                scaleX = itemScale
                                scaleY = itemScale
                                translationY = itemLiftY
                            }
                        ) {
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
                                fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
