package com.pocketguard.antivirus.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pocketguard.antivirus.BuildConfig
import com.pocketguard.antivirus.data.QuarantineManager
import com.pocketguard.antivirus.data.ScanRepository
import com.pocketguard.antivirus.model.AppRiskResult
import com.pocketguard.antivirus.model.CacheCleanupResult
import com.pocketguard.antivirus.model.DashboardTab
import com.pocketguard.antivirus.model.DeviceSecurityReport
import com.pocketguard.antivirus.model.FileScanResult
import com.pocketguard.antivirus.model.JunkFileItem
import com.pocketguard.antivirus.model.MemoryStats
import com.pocketguard.antivirus.model.QuarantineItem
import com.pocketguard.antivirus.model.RamCleanupResult
import com.pocketguard.antivirus.model.ScanProgress
import com.pocketguard.antivirus.model.ScanSession
import com.pocketguard.antivirus.model.ScannerSettings
import com.pocketguard.antivirus.model.UrlScanResult
import com.pocketguard.antivirus.scanner.AppScanner
import com.pocketguard.antivirus.scanner.DeviceSecurityAuditor
import com.pocketguard.antivirus.scanner.FileScanner
import com.pocketguard.antivirus.scanner.PhishingChecker
import com.pocketguard.antivirus.scanner.SignatureDatabase
import com.pocketguard.antivirus.scanner.SystemOptimizer
import com.pocketguard.antivirus.updater.AppReleaseManifest
import com.pocketguard.antivirus.updater.AppUpdateState
import com.pocketguard.antivirus.updater.DefinitionSyncScheduler
import com.pocketguard.antivirus.updater.OnlineUpdater
import com.pocketguard.antivirus.updater.SignatureFeedStore
import com.pocketguard.antivirus.updater.UpdateConfig
import com.pocketguard.antivirus.updater.UpdateParsers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

data class PocketGuardUiState(
    val activeTab: DashboardTab = DashboardTab.SHIELD,
    val progress: ScanProgress = ScanProgress(),
    val fileResults: List<FileScanResult> = emptyList(),
    val appResults: List<AppRiskResult> = emptyList(),
    val quarantineItems: List<QuarantineItem> = emptyList(),
    val scanHistory: List<ScanSession> = emptyList(),
    val settings: ScannerSettings = ScannerSettings(),
    val updateConfig: UpdateConfig = UpdateConfig(),
    val appUpdateState: AppUpdateState = AppUpdateState.Idle,
    val isUpdatingDefinitions: Boolean = false,
    val definitionsStatusMessage: String? = null,
    val currentVersionName: String = BuildConfig.VERSION_NAME,
    val currentVersionCode: Int = BuildConfig.VERSION_CODE,
    val signatureVersion: String = "",
    val signatureCount: Int = 0,
    val hasDirectStorageAccess: Boolean = false,
    val memoryStats: MemoryStats = MemoryStats(),
    val isClearingCache: Boolean = false,
    val isCleaningRam: Boolean = false,
    val lastCacheCleanup: CacheCleanupResult? = null,
    val lastRamCleanup: RamCleanupResult? = null,
    val junkFiles: List<JunkFileItem> = emptyList(),
    val isScanningJunk: Boolean = false,
    val securityReport: DeviceSecurityReport? = null,
    val urlScanResult: UrlScanResult? = null,
    val selectedFileResult: FileScanResult? = null,
    val selectedAppResult: AppRiskResult? = null,
    val bannerMessage: String? = null
) {
    val activeFileThreats: Int get() = fileResults.count { it.isThreat && !it.quarantined }
    val activeFileSuspicious: Int get() = fileResults.count { it.isSuspicious && !it.quarantined }
    val highRiskApps: Int get() = appResults.count { it.riskScore >= 60 }
    val suspiciousApps: Int get() = appResults.count { it.riskScore in 15..59 }
    val lastScanMillis: Long? get() = scanHistory.firstOrNull()?.timestampMillis
}

class PocketGuardViewModel(application: Application) : AndroidViewModel(application) {
    private val feedStore = SignatureFeedStore(application.filesDir)
    private var signatures: SignatureDatabase = feedStore.loadSignatureDatabase()
    private var fileScanner = FileScanner(application, signatures)
    private var appScanner = AppScanner(application, signatures)
    private val quarantineManager = QuarantineManager(application.filesDir)
    private val repository = ScanRepository(application.filesDir)
    private val onlineUpdater = OnlineUpdater(application)
    private val optimizer = SystemOptimizer(application)
    private val securityAuditor = DeviceSecurityAuditor(application)

    private var currentScanJob: Job? = null

    private val _uiState = MutableStateFlow(
        PocketGuardUiState(
            quarantineItems = quarantineManager.listItems(),
            scanHistory = repository.loadHistory(),
            settings = repository.loadSettings(),
            updateConfig = repository.loadUpdateConfig(BuildConfig.DEFAULT_UPDATE_REPO),
            signatureVersion = signatures.version,
            signatureCount = signatures.totalSignatures,
            hasDirectStorageAccess = fileScanner.hasDirectStorageAccess(),
            memoryStats = optimizer.getMemoryStats()
        )
    )
    val uiState: StateFlow<PocketGuardUiState> = _uiState.asStateFlow()

    init {
        val initialConfig = _uiState.value.updateConfig
        DefinitionSyncScheduler.schedule(application, initialConfig)
        maybeAutoUpdateDefinitions(initialConfig)
        runDeviceSecurityAudit()
    }

    fun selectTab(tab: DashboardTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun refreshPermissions() {
        _uiState.update { it.copy(hasDirectStorageAccess = fileScanner.hasDirectStorageAccess()) }
    }

    fun refreshAutoSyncState() {
        val reloadedConfig = repository.loadUpdateConfig(BuildConfig.DEFAULT_UPDATE_REPO)
        val reloadedDb = feedStore.loadSignatureDatabase()
        if (reloadedDb.version != signatures.version || reloadedDb.totalSignatures != signatures.totalSignatures) {
            signatures = reloadedDb
            fileScanner = FileScanner(getApplication(), signatures)
            appScanner = AppScanner(getApplication(), signatures)
        }
        _uiState.update {
            it.copy(
                updateConfig = reloadedConfig,
                signatureVersion = signatures.version,
                signatureCount = signatures.totalSignatures
            )
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    fun selectFileDetail(result: FileScanResult?) {
        _uiState.update { it.copy(selectedFileResult = result) }
    }

    fun selectAppDetail(result: AppRiskResult?) {
        _uiState.update { it.copy(selectedAppResult = result) }
    }

    fun saveUpdateConfig(githubRepo: String, definitionsUrl: String) {
        val current = _uiState.value.updateConfig
        val updated = current.copy(
            githubRepo = githubRepo.trim(),
            definitionsUrl = definitionsUrl.trim()
        )
        repository.saveUpdateConfig(updated)
        DefinitionSyncScheduler.schedule(getApplication(), updated)
        _uiState.update {
            it.copy(
                updateConfig = updated,
                appUpdateState = AppUpdateState.Idle,
                bannerMessage = "Update source saved."
            )
        }
    }

    fun updateAutoSyncConfig(transform: (UpdateConfig) -> UpdateConfig) {
        val updated = transform(_uiState.value.updateConfig)
        repository.saveUpdateConfig(updated)
        DefinitionSyncScheduler.schedule(getApplication(), updated)
        _uiState.update { it.copy(updateConfig = updated) }
        if (updated.autoUpdateDefinitions) {
            maybeAutoUpdateDefinitions(updated)
        }
    }

    private fun maybeAutoUpdateDefinitions(config: UpdateConfig) {
        if (_uiState.value.isUpdatingDefinitions) return
        val now = System.currentTimeMillis()
        if (!config.isDefinitionsSyncDue(now)) return
        if (!DefinitionSyncScheduler.isNetworkAllowed(getApplication(), config.autoUpdateWifiOnly)) return
        updateDefinitions(isAuto = true)
    }

    fun checkForAppUpdates() {
        val url = _uiState.value.updateConfig.resolvedVersionUrl
        if (url == null) {
            _uiState.update {
                it.copy(
                    appUpdateState = AppUpdateState.Error(
                        "Set a GitHub repository (owner/repo) under Update Source first."
                    )
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(appUpdateState = AppUpdateState.Checking) }
            onlineUpdater.fetchReleaseManifest(url)
                .onSuccess { manifest ->
                    if (UpdateParsers.isNewerVersion(manifest.versionCode, BuildConfig.VERSION_CODE)) {
                        _uiState.update { it.copy(appUpdateState = AppUpdateState.UpdateAvailable(manifest)) }
                    } else {
                        _uiState.update {
                            it.copy(appUpdateState = AppUpdateState.UpToDate(BuildConfig.VERSION_NAME))
                        }
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            appUpdateState = AppUpdateState.Error(
                                "Update check failed: ${err.message ?: "unable to reach server"}"
                            )
                        )
                    }
                }
        }
    }

    fun downloadAppUpdate(manifest: AppReleaseManifest) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(appUpdateState = AppUpdateState.Downloading(manifest, 0f, 0L, 0L))
            }
            onlineUpdater.downloadAndVerifyApk(manifest) { progress, read, total ->
                _uiState.update {
                    it.copy(appUpdateState = AppUpdateState.Downloading(manifest, progress, read, total))
                }
            }.onSuccess { apkFile ->
                _uiState.update {
                    it.copy(
                        appUpdateState = AppUpdateState.ReadyToInstall(manifest, apkFile.absolutePath),
                        bannerMessage = "Prysm APK Guard v${manifest.versionName} downloaded and SHA-256 verified."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(appUpdateState = AppUpdateState.Error(err.message ?: "Download failed"))
                }
            }
        }
    }

    fun installDownloadedUpdate(apkPath: String) {
        if (!onlineUpdater.canInstallPackages()) {
            _uiState.update {
                it.copy(bannerMessage = "Allow 'Install unknown apps' for Prysm APK Guard, then tap Install Update again.")
            }
            onlineUpdater.launchInstallUnknownAppsSettings()
            return
        }
        onlineUpdater.launchApkInstaller(File(apkPath))
            .onFailure { err ->
                _uiState.update {
                    it.copy(bannerMessage = "Could not launch installer: ${err.message ?: "unknown error"}")
                }
            }
    }

    fun updateDefinitions(isAuto: Boolean = false) {
        val url = _uiState.value.updateConfig.resolvedDefinitionsUrl
        if (url == null) {
            if (!isAuto) {
                _uiState.update {
                    it.copy(
                        definitionsStatusMessage = "Set a GitHub repository (owner/repo) or an HTTPS signatures.json URL first."
                    )
                }
            }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isUpdatingDefinitions = true,
                    definitionsStatusMessage = if (isAuto) "Checking definitions automatically..." else "Downloading signature feed..."
                )
            }
            val now = System.currentTimeMillis()
            onlineUpdater.fetchDefinitionsJson(url)
                .mapCatching { json -> feedStore.saveFeedJson(json).getOrThrow() }
                .onSuccess { feed ->
                    signatures = feedStore.loadSignatureDatabase()
                    fileScanner = FileScanner(getApplication(), signatures)
                    appScanner = AppScanner(getApplication(), signatures)
                    val summary = if (isAuto) {
                        "Auto-updated to v${feed.version} (+${feed.sha256.size} SHA-256, +${feed.md5.size} MD5)."
                    } else {
                        "Updated to v${feed.version} (+${feed.sha256.size} SHA-256, +${feed.md5.size} MD5)."
                    }
                    val updatedConfig = _uiState.value.updateConfig.copy(
                        lastDefinitionsSyncMillis = now,
                        lastAutoSyncAttemptMillis = now,
                        lastAutoSyncResult = summary
                    )
                    repository.saveUpdateConfig(updatedConfig)
                    _uiState.update {
                        it.copy(
                            isUpdatingDefinitions = false,
                            updateConfig = updatedConfig,
                            signatureVersion = signatures.version,
                            signatureCount = signatures.totalSignatures,
                            definitionsStatusMessage = summary,
                            bannerMessage = if (isAuto) it.bannerMessage else "Definitions updated to v${feed.version}."
                        )
                    }
                }
                .onFailure { err ->
                    val errMsg = if (isAuto) {
                        "Auto-sync failed: ${err.message ?: "network error"}"
                    } else {
                        "Definition update failed: ${err.message ?: "unknown error"}"
                    }
                    val updatedConfig = _uiState.value.updateConfig.copy(
                        lastAutoSyncAttemptMillis = now,
                        lastAutoSyncResult = errMsg
                    )
                    repository.saveUpdateConfig(updatedConfig)
                    _uiState.update {
                        it.copy(
                            isUpdatingDefinitions = false,
                            updateConfig = updatedConfig,
                            definitionsStatusMessage = errMsg
                        )
                    }
                }
        }
    }

    fun cancelScan() {
        currentScanJob?.cancel()
        currentScanJob = null
        _uiState.update {
            it.copy(
                progress = ScanProgress(isScanning = false),
                bannerMessage = "Scan cancelled."
            )
        }
    }

    fun refreshTelemetry() {
        _uiState.update {
            it.copy(
                hasDirectStorageAccess = fileScanner.hasDirectStorageAccess(),
                memoryStats = optimizer.getMemoryStats()
            )
        }
    }

    fun scanAllStorage(switchToFilesTab: Boolean = true) {
        if (!fileScanner.hasDirectStorageAccess()) {
            _uiState.update {
                it.copy(bannerMessage = "Enable direct storage access for Full Scan (Internal + SD Card).")
            }
            return
        }
        val roots = optimizer.discoverStorageRoots()
        if (roots.isEmpty()) {
            _uiState.update { it.copy(bannerMessage = "No readable storage volumes found.") }
            return
        }
        launchFileScan(
            sessionType = "Full Scan (${roots.joinToString(" + ") { it.first }})",
            switchToFilesTab = switchToFilesTab
        ) {
            fileScanner.scanAllStorage(
                roots = roots,
                settings = _uiState.value.settings,
                onProgress = { progress -> _uiState.update { it.copy(progress = progress) } }
            )
        }
    }

    fun scanInternalStorage(switchToFilesTab: Boolean = true) {
        if (!fileScanner.hasDirectStorageAccess()) {
            _uiState.update {
                it.copy(bannerMessage = "Enable direct storage access to scan Internal Storage.")
            }
            return
        }
        val roots = optimizer.getInternalStorageRoots()
        if (roots.isEmpty()) {
            _uiState.update { it.copy(bannerMessage = "Internal Storage root not readable.") }
            return
        }
        launchFileScan(
            sessionType = "Internal Storage Scan",
            switchToFilesTab = switchToFilesTab
        ) {
            fileScanner.scanAllStorage(
                roots = roots,
                settings = _uiState.value.settings,
                onProgress = { progress -> _uiState.update { it.copy(progress = progress) } }
            )
        }
    }

    /**
     * Scans any detected mounted SD card / removable volume directly.
     * Returns false when no removable SD card is directly mounted so UI can open SAF folder picker.
     */
    fun scanSdCard(switchToFilesTab: Boolean = true): Boolean {
        val sdRoots = optimizer.getSdCardRoots()
        if (sdRoots.isEmpty()) {
            _uiState.update {
                it.copy(bannerMessage = "No mounted SD card detected automatically — select your SD card or USB drive in the picker.")
            }
            return false
        }
        if (!fileScanner.hasDirectStorageAccess()) {
            _uiState.update {
                it.copy(bannerMessage = "Enable direct storage access or pick your SD card folder manually.")
            }
            return false
        }
        launchFileScan(
            sessionType = "SD Card Scan (${sdRoots.joinToString(", ") { it.first }})",
            switchToFilesTab = switchToFilesTab
        ) {
            fileScanner.scanAllStorage(
                roots = sdRoots,
                settings = _uiState.value.settings,
                onProgress = { progress -> _uiState.update { it.copy(progress = progress) } }
            )
        }
        return true
    }

    fun clearCache() {
        viewModelScope.launch {
            _uiState.update { it.copy(isClearingCache = true) }
            val hasAccess = fileScanner.hasDirectStorageAccess()
            val result = optimizer.clearCacheMemory(hasStorageAccess = hasAccess)
            val updatedStats = optimizer.getMemoryStats()
            val freedText = com.pocketguard.antivirus.ui.components.formatBytes(result.bytesFreed)
            _uiState.update {
                it.copy(
                    isClearingCache = false,
                    lastCacheCleanup = result,
                    memoryStats = updatedStats,
                    bannerMessage = when {
                        result.bytesFreed > 0L -> "Cache cleared: $freedText freed (${result.filesRemoved} file(s))."
                        !hasAccess -> "Prysm cache cleared. Enable All Files Access to also clean shared thumbnails/temp caches."
                        else -> "No temporary or thumbnail cache files found. Use Storage Settings for other apps' private caches."
                    }
                )
            }
        }
    }

    fun cleanRam() {
        viewModelScope.launch {
            _uiState.update { it.copy(isCleaningRam = true) }
            val result = optimizer.cleanRam()
            val updatedStats = optimizer.getMemoryStats()
            val reclaimedText = com.pocketguard.antivirus.ui.components.formatBytes(result.reclaimedBytes)
            _uiState.update {
                it.copy(
                    isCleaningRam = false,
                    lastRamCleanup = result,
                    memoryStats = updatedStats,
                    bannerMessage = if (result.reclaimedBytes > 0L) {
                        "RAM cleaned: $reclaimedText freed (${result.appsStoppedCount} background app(s) signalled)."
                    } else {
                        "Sent stop signal to ${result.appsStoppedCount} background app(s). Android keeps some memory cached for fast launch."
                    }
                )
            }
        }
    }

    fun scanJunkFiles() {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningJunk = true) }
            val found = optimizer.findJunkFiles()
            _uiState.update {
                it.copy(
                    isScanningJunk = false,
                    junkFiles = found,
                    bannerMessage = if (found.isEmpty()) "No leftover APKs or junk files found." else "Found ${found.size} cleanable item(s)."
                )
            }
        }
    }

    fun deleteJunkFile(item: JunkFileItem) {
        val deleted = optimizer.deleteJunkFile(item.path)
        _uiState.update { state ->
            state.copy(
                junkFiles = if (deleted) state.junkFiles.filterNot { it.path == item.path } else state.junkFiles,
                memoryStats = optimizer.getMemoryStats(),
                bannerMessage = if (deleted) "Deleted '${item.name}'." else "Could not delete '${item.name}'."
            )
        }
    }

    fun runDeviceSecurityAudit() {
        val report = securityAuditor.runAudit(fileScanner.hasDirectStorageAccess())
        _uiState.update { it.copy(securityReport = report) }
    }

    fun checkUrl(rawUrl: String) {
        if (rawUrl.isBlank()) return
        val result = PhishingChecker.analyze(rawUrl)
        _uiState.update { it.copy(urlScanResult = result) }
    }

    fun scanDownloads(switchToFilesTab: Boolean = true) {
        if (!fileScanner.hasDirectStorageAccess()) {
            _uiState.update {
                it.copy(bannerMessage = "Grant storage access to scan Downloads directly, or use Pick Folder.")
            }
            return
        }
        launchFileScan(
            sessionType = "Downloads Scan",
            switchToFilesTab = switchToFilesTab
        ) {
            fileScanner.scanDirectory(
                directory = fileScanner.getDownloadsDirectory(),
                settings = _uiState.value.settings,
                label = "Scanning Downloads",
                onProgress = { progress -> _uiState.update { it.copy(progress = progress) } }
            )
        }
    }

    fun scanSingleUri(uri: Uri) {
        launchFileScan(
            sessionType = "Single File Scan",
            switchToFilesTab = true,
            mergeResults = true
        ) {
            fileScanner.scanSingleUri(
                uri = uri,
                settings = _uiState.value.settings,
                onProgress = { progress -> _uiState.update { it.copy(progress = progress) } }
            )
        }
    }

    fun scanFolderUri(treeUri: Uri) {
        launchFileScan(
            sessionType = "Folder Scan",
            switchToFilesTab = true
        ) {
            fileScanner.scanDocumentTree(
                treeUri = treeUri,
                settings = _uiState.value.settings,
                onProgress = { progress -> _uiState.update { it.copy(progress = progress) } }
            )
        }
    }

    fun runSelfTest() {
        launchFileScan(
            sessionType = "EICAR Self-Test",
            switchToFilesTab = true
        ) {
            fileScanner.runSelfTest(
                settings = _uiState.value.settings,
                onProgress = { progress -> _uiState.update { it.copy(progress = progress) } }
            )
        }
    }

    fun scanInstalledApps(switchToAppsTab: Boolean = true) {
        currentScanJob?.cancel()
        currentScanJob = viewModelScope.launch {
            val start = System.currentTimeMillis()
            if (switchToAppsTab) {
                _uiState.update { it.copy(activeTab = DashboardTab.APPS) }
            }
            try {
                val results = appScanner.scanInstalledApps(
                    includeSystemApps = false,
                    settings = _uiState.value.settings,
                    onProgress = { progress -> _uiState.update { it.copy(progress = progress) } }
                )
                val duration = System.currentTimeMillis() - start
                val threats = results.count { it.riskScore >= 60 }
                val suspicious = results.count { it.riskScore in 15..59 }
                val history = repository.recordSession(
                    ScanSession(
                        id = UUID.randomUUID().toString(),
                        type = "App & APK Audit",
                        timestampMillis = System.currentTimeMillis(),
                        itemsScanned = results.size,
                        threatsFound = threats,
                        suspiciousFound = suspicious,
                        durationMillis = duration
                    )
                )
                _uiState.update {
                    it.copy(
                        appResults = results,
                        scanHistory = history,
                        progress = ScanProgress(isScanning = false),
                        bannerMessage = "Audited ${results.size} apps • $threats high risk, $suspicious warnings"
                    )
                }
            } catch (_: CancellationException) {
                _uiState.update { it.copy(progress = ScanProgress(isScanning = false)) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        progress = ScanProgress(isScanning = false),
                        bannerMessage = "App scan error: ${e.message ?: "unknown error"}"
                    )
                }
            }
        }
    }

    fun quarantineFile(result: FileScanResult) {
        viewModelScope.launch {
            if (result.filePath != null) {
                quarantineManager.quarantineFile(result)
                    .onSuccess {
                        _uiState.update { state ->
                            state.copy(
                                fileResults = state.fileResults.map {
                                    if (it.id == result.id) it.copy(quarantined = true) else it
                                },
                                quarantineItems = quarantineManager.listItems(),
                                selectedFileResult = state.selectedFileResult?.let { sel ->
                                    if (sel.id == result.id) sel.copy(quarantined = true) else sel
                                },
                                bannerMessage = "Quarantined '${result.fileName}' safely in Vault."
                            )
                        }
                    }
                    .onFailure { err ->
                        _uiState.update { it.copy(bannerMessage = "Quarantine failed: ${err.message}") }
                    }
            } else if (result.contentUri != null) {
                val deleted = fileScanner.deleteSafDocument(result.contentUri)
                _uiState.update { state ->
                    state.copy(
                        fileResults = if (deleted) state.fileResults.filterNot { it.id == result.id } else state.fileResults,
                        selectedFileResult = if (deleted) null else state.selectedFileResult,
                        bannerMessage = if (deleted) {
                            "Deleted '${result.fileName}'."
                        } else {
                            "Android prevented deleting this document directly. Remove it from your Files app."
                        }
                    )
                }
            }
        }
    }

    fun deleteDirectFile(result: FileScanResult) {
        val path = result.filePath
        val deleted = when {
            path != null -> runCatching { File(path).delete() }.getOrDefault(false)
            result.contentUri != null -> fileScanner.deleteSafDocument(result.contentUri)
            else -> false
        }
        _uiState.update { state ->
            state.copy(
                fileResults = if (deleted) state.fileResults.filterNot { it.id == result.id } else state.fileResults,
                selectedFileResult = if (deleted) null else state.selectedFileResult,
                bannerMessage = if (deleted) "Deleted '${result.fileName}'." else "Could not delete '${result.fileName}'."
            )
        }
    }

    fun restoreQuarantineItem(item: QuarantineItem) {
        quarantineManager.restoreItem(item)
            .onSuccess { restored ->
                _uiState.update {
                    it.copy(
                        quarantineItems = quarantineManager.listItems(),
                        bannerMessage = "Restored '${restored.name}'."
                    )
                }
            }
            .onFailure { err ->
                _uiState.update { it.copy(bannerMessage = "Restore failed: ${err.message}") }
            }
    }

    fun deleteQuarantineItem(item: QuarantineItem) {
        quarantineManager.deleteItem(item)
        _uiState.update {
            it.copy(
                quarantineItems = quarantineManager.listItems(),
                bannerMessage = "Permanently removed '${item.originalName}'."
            )
        }
    }

    fun updateSettings(transform: (ScannerSettings) -> ScannerSettings) {
        val updated = transform(_uiState.value.settings)
        repository.saveSettings(updated)
        _uiState.update { it.copy(settings = updated) }
    }

    private fun launchFileScan(
        sessionType: String,
        switchToFilesTab: Boolean,
        mergeResults: Boolean = false,
        block: suspend () -> List<FileScanResult>
    ) {
        currentScanJob?.cancel()
        currentScanJob = viewModelScope.launch {
            val start = System.currentTimeMillis()
            if (switchToFilesTab) {
                _uiState.update { it.copy(activeTab = DashboardTab.FILES) }
            }
            try {
                val results = block()
                val duration = System.currentTimeMillis() - start
                val threats = results.count { it.isThreat }
                val suspicious = results.count { it.isSuspicious }
                val history = repository.recordSession(
                    ScanSession(
                        id = UUID.randomUUID().toString(),
                        type = sessionType,
                        timestampMillis = System.currentTimeMillis(),
                        itemsScanned = results.size,
                        threatsFound = threats,
                        suspiciousFound = suspicious,
                        durationMillis = duration
                    )
                )
                _uiState.update { state ->
                    val combined = if (mergeResults) {
                        (results + state.fileResults)
                            .distinctBy { it.displayPath + ":" + it.sha256 }
                            .sortedByDescending { it.riskScore }
                    } else {
                        results
                    }
                    state.copy(
                        fileResults = combined,
                        scanHistory = history,
                        progress = ScanProgress(isScanning = false),
                        bannerMessage = if (results.isEmpty()) {
                            "No files found to scan."
                        } else {
                            "$sessionType finished: ${results.size} scanned, $threats threat(s), $suspicious warning(s)."
                        }
                    )
                }
            } catch (_: CancellationException) {
                _uiState.update { it.copy(progress = ScanProgress(isScanning = false)) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        progress = ScanProgress(isScanning = false),
                        bannerMessage = "Scan error: ${e.message ?: "unknown error"}"
                    )
                }
            }
        }
    }
}
