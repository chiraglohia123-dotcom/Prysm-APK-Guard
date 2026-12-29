package com.pocketguard.antivirus.scanner

import android.app.ActivityManager
import android.content.Context
import android.os.Environment
import android.os.StatFs
import com.pocketguard.antivirus.model.CacheCleanupResult
import com.pocketguard.antivirus.model.JunkFileItem
import com.pocketguard.antivirus.model.MemoryStats
import com.pocketguard.antivirus.model.StorageVolumeInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Provides real RAM telemetry, internal + removable SD card discovery,
 * safe app cache cleanup, and Downloads junk/stale-APK discovery.
 */
class SystemOptimizer(private val context: Context) {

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

        // Primary internal shared storage
        addIfValid("Internal Storage", Environment.getExternalStorageDirectory())

        // Discover removable SD cards / USB OTG volumes via getExternalFilesDirs
        val appDirs = context.getExternalFilesDirs(null)
        appDirs.forEachIndexed { index, dir ->
            if (dir != null) {
                // Path is typically /storage/<UUID>/Android/data/<pkg>/files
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

        // Fallback check on /storage for mounted readable volume directories (excluding self/emulated)
        runCatching {
            val storageDir = File("/storage")
            storageDir.listFiles()?.forEach { entry ->
                val name = entry.name
                if (entry.isDirectory && name != "emulated" && name != "self" && entry.canRead()) {
                    addIfValid("SD Card ($name)", entry)
                }
            }
        }

        return roots
    }

    fun getMemoryStats(): MemoryStats {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)

        val volumes = discoverStorageRoots().mapNotNull { (label, dir) ->
            runCatching {
                val stat = StatFs(dir.absolutePath)
                StorageVolumeInfo(
                    label = label,
                    path = dir.absolutePath,
                    isRemovable = label.startsWith("SD Card"),
                    totalBytes = stat.totalBytes,
                    freeBytes = stat.availableBytes
                )
            }.getOrNull()
        }

        val appCacheBytes = computeDirSize(context.cacheDir) +
            computeDirSize(context.codeCacheDir) +
            (context.externalCacheDir?.let { computeDirSize(it) } ?: 0L)

        return MemoryStats(
            totalRamBytes = mi.totalMem,
            availableRamBytes = mi.availMem,
            isLowMemory = mi.lowMemory,
            appCacheBytes = appCacheBytes,
            storageVolumes = volumes
        )
    }

    suspend fun clearAppCache(): CacheCleanupResult = withContext(Dispatchers.IO) {
        val beforeRam = getAvailableRamBytes()
        var bytesFreed = 0L
        var filesRemoved = 0

        val cacheDirs = listOfNotNull(
            context.cacheDir,
            context.codeCacheDir,
            context.externalCacheDir
        )
        for (dir in cacheDirs) {
            val (freed, count) = wipeChildren(dir)
            bytesFreed += freed
            filesRemoved += count
        }

        // Encourage JVM garbage collection inside our own process (honest, non-spoofed)
        System.gc()
        val afterRam = getAvailableRamBytes()

        CacheCleanupResult(
            bytesFreed = bytesFreed,
            filesRemoved = filesRemoved,
            ramBeforeBytes = beforeRam,
            ramAfterBytes = afterRam
        )
    }

    suspend fun findJunkFiles(maxItems: Int = 80): List<JunkFileItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<JunkFileItem>()
        val roots = discoverStorageRoots()
        val now = System.currentTimeMillis()
        val staleThresholdMs = 30L * 24 * 60 * 60 * 1000
        val tempExtensions = setOf("tmp", "temp", "log", "bak", "chk", "crdownload", "part")

        for ((_, root) in roots) {
            val downloads = File(root, Environment.DIRECTORY_DOWNLOADS)
            if (downloads.exists() && downloads.canRead()) {
                scanJunkDir(downloads, items, now, staleThresholdMs, tempExtensions, maxItems, depth = 0)
            }
        }
        items.sortedByDescending { it.sizeBytes }
    }

    fun deleteJunkFile(path: String): Boolean = runCatching {
        val file = File(path)
        file.exists() && file.isFile && file.delete()
    }.getOrDefault(false)

    private fun scanJunkDir(
        dir: File,
        out: MutableList<JunkFileItem>,
        now: Long,
        staleMs: Long,
        tempExts: Set<String>,
        maxItems: Int,
        depth: Int
    ) {
        if (depth > 3 || out.size >= maxItems) return
        val children = dir.listFiles() ?: return
        for (f in children) {
            if (out.size >= maxItems) return
            if (f.isDirectory) {
                scanJunkDir(f, out, now, staleMs, tempExts, maxItems, depth + 1)
            } else if (f.isFile && f.canWrite()) {
                val ext = f.extension.lowercase()
                val size = f.length()
                val category = when {
                    ext in setOf("apk", "xapk", "apks") -> "Leftover APK Installer"
                    ext in tempExts -> "Temporary / Partial File"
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

    private fun getAvailableRamBytes(): Long {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return 0L
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        return mi.availMem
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

    private fun computeDirSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        var total = 0L
        val children = dir.listFiles() ?: return 0L
        for (f in children) {
            total += if (f.isDirectory) computeDirSize(f) else f.length()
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
