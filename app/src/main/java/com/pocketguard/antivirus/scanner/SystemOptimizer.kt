package com.pocketguard.antivirus.scanner

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import com.pocketguard.antivirus.model.CacheCleanupResult
import com.pocketguard.antivirus.model.JunkFileItem
import com.pocketguard.antivirus.model.MemoryStats
import com.pocketguard.antivirus.model.RamCleanupResult
import com.pocketguard.antivirus.model.StorageVolumeInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Provides real RAM telemetry, internal + removable SD card discovery (via StorageManager,
 * getExternalFilesDirs, and /storage fallback), real app + shared thumbnail/temp cache cleanup,
 * background cached-app RAM cleanup, and leftover APK junk discovery.
 */
class SystemOptimizer(private val context: Context) {

    private val tempExtensions = setOf("tmp", "temp", "log", "bak", "chk", "crdownload", "part")

    private val sharedCacheRelPaths = listOf(
        ".thumbnails",
        "DCIM/.thumbnails",
        "Pictures/.thumbnails",
        "Movies/.thumbnails",
        "Music/.thumbnails",
        "Download/.thumbnails",
        "Android/media/com.whatsapp/WhatsApp/Media/.Links",
        "WhatsApp/Media/.Links"
    )

    fun discoverStorageRoots(): List<Pair<String, File>> {
        val seenCanonical = mutableSetOf<String>()
        val roots = mutableListOf<Pair<String, File>>()

        fun addIfValid(label: String, dir: File?) {
            if (dir == null || !dir.exists() || !dir.isDirectory) return
            val canonical = runCatching { dir.canonicalPath }.getOrDefault(dir.absolutePath)
            if (canonical in seenCanonical) return
            if (dir.canRead()) {
                seenCanonical.add(canonical)
                roots.add(label to dir)
            }
        }

        // 1. Primary internal shared storage
        addIfValid("Internal Storage", Environment.getExternalStorageDirectory())

        // 2. StorageManager.storageVolumes (most accurate on Android 11–15 for SD cards & USB OTG)
        runCatching {
            val sm = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
            sm?.storageVolumes?.forEach { vol ->
                val dir = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    vol.directory
                } else {
                    null
                }
                if (dir != null) {
                    val desc = vol.getDescription(context)?.takeIf { it.isNotBlank() }
                    val label = when {
                        vol.isPrimary -> "Internal Storage"
                        vol.isRemovable -> if (desc != null) "SD Card ($desc)" else "SD Card (${dir.name})"
                        else -> desc ?: "External (${dir.name})"
                    }
                    addIfValid(label, dir)
                }
            }
        }

        // 3. Fallback via getExternalFilesDirs climbing to volume root
        context.getExternalFilesDirs(null).forEachIndexed { index, dir ->
            if (dir != null) {
                val root = climbToVolumeRoot(dir)
                val isPrimary = index == 0
                val isRemovable = !isPrimary && runCatching { Environment.isExternalStorageRemovable(dir) }.getOrDefault(true)
                val label = when {
                    isPrimary -> "Internal Storage"
                    isRemovable -> "SD Card (${root.name})"
                    else -> "External (${root.name})"
                }
                addIfValid(label, root)
            }
        }

        // 4. Fallback scan of /storage for mounted removable volume UUID directories
        runCatching {
            val storageDir = File("/storage")
            val skipNames = setOf("emulated", "self", "knox-emulated", "sdcard0")
            storageDir.listFiles()?.forEach { entry ->
                val name = entry.name
                if (entry.isDirectory && name !in skipNames && entry.canRead()) {
                    addIfValid("SD Card ($name)", entry)
                }
            }
        }

        return roots
    }

    fun getInternalStorageRoots(): List<Pair<String, File>> =
        discoverStorageRoots().filter { !it.first.startsWith("SD Card") && !it.first.startsWith("External") }

    fun getSdCardRoots(): List<Pair<String, File>> =
        discoverStorageRoots().filter { it.first.startsWith("SD Card") || it.first.startsWith("External") }

    fun getMemoryStats(): MemoryStats {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)

        val roots = discoverStorageRoots()
        val volumes = roots.mapNotNull { (label, dir) ->
            runCatching {
                val stat = StatFs(dir.absolutePath)
                StorageVolumeInfo(
                    label = label,
                    path = dir.absolutePath,
                    isRemovable = label.startsWith("SD Card") || label.startsWith("External"),
                    totalBytes = stat.totalBytes,
                    freeBytes = stat.availableBytes
                )
            }.getOrNull()
        }

        val appCacheBytes = computeDirSize(context.cacheDir) +
            computeDirSize(context.codeCacheDir) +
            (context.externalCacheDir?.let { computeDirSize(it) } ?: 0L)

        val sharedCacheBytes = estimateSharedCacheBytes(roots.map { it.second })

        return MemoryStats(
            totalRamBytes = mi.totalMem,
            availableRamBytes = mi.availMem,
            isLowMemory = mi.lowMemory,
            appCacheBytes = appCacheBytes,
            sharedCacheBytes = sharedCacheBytes,
            storageVolumes = volumes
        )
    }

    /**
     * Cleans Prysm's own cache dirs plus accessible shared-storage thumbnail caches
     * and temporary files (.tmp/.part/.crdownload/.log/.bak) across Internal + SD volumes.
     */
    suspend fun clearCacheMemory(hasStorageAccess: Boolean): CacheCleanupResult = withContext(Dispatchers.IO) {
        var appBytesFreed = 0L
        var sharedBytesFreed = 0L
        var filesRemoved = 0

        // 1. Prysm app private cache directories
        val appCacheDirs = listOfNotNull(
            context.cacheDir,
            context.codeCacheDir,
            context.externalCacheDir
        )
        for (dir in appCacheDirs) {
            val (freed, count) = wipeChildren(dir)
            appBytesFreed += freed
            filesRemoved += count
        }

        // 2. Shared storage thumbnail caches & temp files (when storage access is granted)
        if (hasStorageAccess) {
            val roots = discoverStorageRoots().map { it.second }
            for (root in roots) {
                for (rel in sharedCacheRelPaths) {
                    val thumbDir = File(root, rel)
                    if (thumbDir.exists() && thumbDir.isDirectory && thumbDir.canWrite()) {
                        val (freed, count) = wipeChildren(thumbDir)
                        sharedBytesFreed += freed
                        filesRemoved += count
                    }
                }
                val downloads = File(root, Environment.DIRECTORY_DOWNLOADS)
                if (downloads.exists() && downloads.isDirectory) {
                    val (freed, count) = wipeTempFilesInDir(downloads, depth = 0)
                    sharedBytesFreed += freed
                    filesRemoved += count
                }
            }
        }

        CacheCleanupResult(
            bytesFreed = appBytesFreed + sharedBytesFreed,
            filesRemoved = filesRemoved,
            appBytesFreed = appBytesFreed,
            sharedBytesFreed = sharedBytesFreed,
            hadStorageAccess = hasStorageAccess
        )
    }

    /**
     * Reclaims Prysm's own JVM heap and, on Android 8–13 (API 26–33), requests the OS to stop
     * cached background processes (including updated/launchable user apps such as browsers).
     * On Android 14+ (API 34+, including 15–17), Google restricts killBackgroundProcesses() to
     * the caller's own package only — so we report that honestly instead of claiming fake kills.
     */
    suspend fun cleanRam(): RamCleanupResult = withContext(Dispatchers.IO) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val beforeMi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(beforeMi)

        val runtime = Runtime.getRuntime()
        val heapBefore = (runtime.totalMemory() - runtime.freeMemory()).coerceAtLeast(0L)
        val restrictedByOs = !com.pocketguard.antivirus.BuildConfig.ENABLE_TASK_KILLER ||
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        val releaseLabel = Build.VERSION.RELEASE ?: "API ${Build.VERSION.SDK_INT}"

        var sentCount = 0
        if (!restrictedByOs && am != null) {
            val selfPkg = context.packageName
            val pm = context.packageManager
            val launcherPkg = runCatching {
                val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                pm.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
            }.getOrNull()

            val protectedPkgs = setOfNotNull(
                selfPkg,
                launcherPkg,
                "android",
                "com.android.systemui",
                "com.android.phone",
                "com.android.settings"
            )

            val targets = mutableSetOf<String>()

            // Active cached/background processes visible to ActivityManager
            am.runningAppProcesses?.forEach { proc ->
                if (proc.importance >= ActivityManager.RunningAppProcessInfo.IMPORTANCE_CACHED) {
                    proc.pkgList?.forEach { pkg ->
                        if (pkg !in protectedPkgs) {
                            targets.add(pkg)
                        }
                    }
                }
            }

            // Installed user apps + launchable updated system apps (e.g. Chrome, YouTube, Maps, Gmail)
            val installed = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getInstalledApplications(0)
                }
            }.getOrDefault(emptyList())

            for (app in installed) {
                val pkg = app.packageName
                if (pkg in protectedPkgs) continue
                val isSystem = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val isUpdatedSystem = (app.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                val hasLauncher = !isSystem || isUpdatedSystem && runCatching {
                    pm.getLaunchIntentForPackage(pkg) != null
                }.getOrDefault(false)
                if (hasLauncher) {
                    targets.add(pkg)
                }
            }

            for (pkg in targets) {
                val ok = runCatching {
                    am.killBackgroundProcesses(pkg)
                    true
                }.getOrDefault(false)
                if (ok) sentCount++
            }
        }

        // Reclaim Prysm's own managed heap memory
        System.gc()
        delay(if (restrictedByOs) 250L else 650L)

        val heapAfter = (runtime.totalMemory() - runtime.freeMemory()).coerceAtLeast(0L)
        val ownHeapFreed = (heapBefore - heapAfter).coerceAtLeast(0L)

        val afterMi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(afterMi)

        RamCleanupResult(
            appsStoppedCount = sentCount,
            ramBeforeBytes = beforeMi.availMem,
            ramAfterBytes = afterMi.availMem,
            totalRamBytes = afterMi.totalMem,
            ownHeapFreedBytes = ownHeapFreed,
            restrictedByOs = restrictedByOs,
            androidReleaseLabel = releaseLabel
        )
    }

    suspend fun findJunkFiles(maxItems: Int = 80): List<JunkFileItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<JunkFileItem>()
        val roots = discoverStorageRoots()
        val now = System.currentTimeMillis()
        val staleThresholdMs = 30L * 24 * 60 * 60 * 1000

        for ((_, root) in roots) {
            val downloads = File(root, Environment.DIRECTORY_DOWNLOADS)
            if (downloads.exists() && downloads.canRead()) {
                scanJunkDir(downloads, items, now, staleThresholdMs, maxItems, depth = 0)
            }
        }
        items.sortedByDescending { it.sizeBytes }
    }

    fun deleteJunkFile(path: String): Boolean = runCatching {
        val file = File(path)
        file.exists() && file.isFile && file.delete()
    }.getOrDefault(false)

    private fun estimateSharedCacheBytes(roots: List<File>): Long {
        var total = 0L
        for (root in roots) {
            for (rel in sharedCacheRelPaths) {
                val thumbDir = File(root, rel)
                if (thumbDir.exists() && thumbDir.isDirectory && thumbDir.canRead()) {
                    total += computeDirSize(thumbDir, maxDepth = 2)
                }
            }
            val downloads = File(root, Environment.DIRECTORY_DOWNLOADS)
            if (downloads.exists() && downloads.isDirectory && downloads.canRead()) {
                total += computeTempSize(downloads, depth = 0)
            }
        }
        return total
    }

    private fun computeTempSize(dir: File, depth: Int): Long {
        if (depth > 2) return 0L
        var total = 0L
        val children = dir.listFiles() ?: return 0L
        for (f in children) {
            if (f.isDirectory) {
                total += computeTempSize(f, depth + 1)
            } else if (f.isFile && f.extension.lowercase() in tempExtensions) {
                total += f.length()
            }
        }
        return total
    }

    private fun wipeTempFilesInDir(dir: File, depth: Int): Pair<Long, Int> {
        if (depth > 2) return 0L to 0
        var freed = 0L
        var count = 0
        val children = dir.listFiles() ?: return 0L to 0
        for (f in children) {
            if (f.isDirectory) {
                val (sf, sc) = wipeTempFilesInDir(f, depth + 1)
                freed += sf
                count += sc
            } else if (f.isFile && f.canWrite() && f.extension.lowercase() in tempExtensions) {
                val len = f.length()
                if (f.delete()) {
                    freed += len
                    count++
                }
            }
        }
        return freed to count
    }

    private fun scanJunkDir(
        dir: File,
        out: MutableList<JunkFileItem>,
        now: Long,
        staleMs: Long,
        maxItems: Int,
        depth: Int
    ) {
        if (depth > 3 || out.size >= maxItems) return
        val children = dir.listFiles() ?: return
        for (f in children) {
            if (out.size >= maxItems) return
            if (f.isDirectory) {
                scanJunkDir(f, out, now, staleMs, maxItems, depth + 1)
            } else if (f.isFile && f.canWrite()) {
                val ext = f.extension.lowercase()
                val size = f.length()
                val category = when {
                    ext in setOf("apk", "xapk", "apks") -> "Installer APK File"
                    ext in tempExtensions -> "Temporary / Partial File"
                    size >= 50L * 1024 * 1024 -> "Large File (≥50 MB)"
                    size == 0L && (now - f.lastModified()) > staleMs -> "Empty Stale File"
                    else -> null
                }
                if (category != null) {
                    out.add(JunkFileItem(f.absolutePath, f.name, size, category))
                }
            }
        }
    }

    private fun climbToVolumeRoot(appExternalDir: File): File {
        var current: File? = appExternalDir
        while (current != null) {
            if (current.name == "Android") {
                return current.parentFile ?: appExternalDir
            }
            current = current.parentFile
        }
        return appExternalDir
    }

    private fun computeDirSize(dir: File?, maxDepth: Int = 4, depth: Int = 0): Long {
        if (dir == null || !dir.exists() || depth > maxDepth) return 0L
        var total = 0L
        val children = dir.listFiles() ?: return 0L
        for (f in children) {
            total += if (f.isDirectory) computeDirSize(f, maxDepth, depth + 1) else f.length()
        }
        return total
    }

    private fun wipeChildren(dir: File): Pair<Long, Int> {
        var freed = 0L
        var count = 0
        val children = dir.listFiles() ?: return 0L to 0
        for (child in children) {
            if (child.isDirectory) {
                val (subFreed, subCount) = wipeChildren(child)
                freed += subFreed
                count += subCount
                child.delete()
            } else if (child.isFile) {
                val len = child.length()
                if (child.delete()) {
                    freed += len
                    count++
                }
            }
        }
        return freed to count
    }
}
