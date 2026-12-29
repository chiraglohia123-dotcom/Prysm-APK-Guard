package com.pocketguard.antivirus.data

import com.pocketguard.antivirus.model.FileScanResult
import com.pocketguard.antivirus.model.QuarantineItem
import com.pocketguard.antivirus.model.Severity
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Safely isolates flagged local files inside app-private storage with randomized `.qtn`
 * filenames and non-executable permissions. Tracks metadata for Restore / Delete.
 */
class QuarantineManager(private val baseDir: File) {
    private val quarantineDir = File(baseDir, "quarantine").apply { mkdirs() }
    private val indexFile = File(quarantineDir, "quarantine_index.json")

    @Synchronized
    fun listItems(): List<QuarantineItem> {
        if (!indexFile.exists()) return emptyList()
        return runCatching {
            val array = JSONArray(indexFile.readText())
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        QuarantineItem(
                            id = obj.getString("id"),
                            originalName = obj.getString("originalName"),
                            originalPath = obj.getString("originalPath"),
                            quarantineFileName = obj.getString("quarantineFileName"),
                            sha256 = obj.getString("sha256"),
                            sizeBytes = obj.getLong("sizeBytes"),
                            threatTitle = obj.getString("threatTitle"),
                            severity = Severity.valueOf(obj.getString("severity")),
                            quarantinedAtMillis = obj.getLong("quarantinedAtMillis")
                        )
                    )
                }
            }.sortedByDescending { it.quarantinedAtMillis }
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun quarantineFile(result: FileScanResult): Result<QuarantineItem> {
        val path = result.filePath
            ?: return Result.failure(IllegalArgumentException("Only direct file paths can be moved into quarantine."))
        val source = File(path)
        if (!source.exists() || !source.isFile) {
            return Result.failure(IllegalStateException("Source file no longer exists."))
        }

        return runCatching {
            quarantineDir.mkdirs()
            val id = UUID.randomUUID().toString()
            val qName = "$id.qtn"
            val target = File(quarantineDir, qName)

            val moved = source.renameTo(target)
            if (!moved) {
                source.inputStream().use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                if (!source.delete()) {
                    target.delete()
                    throw IllegalStateException("Unable to remove original file from storage. Check storage permission.")
                }
            }
            target.setExecutable(false, false)

            val item = QuarantineItem(
                id = id,
                originalName = result.fileName,
                originalPath = source.absolutePath,
                quarantineFileName = qName,
                sha256 = result.sha256,
                sizeBytes = target.length(),
                threatTitle = result.findings.firstOrNull()?.title ?: "Flagged file",
                severity = result.severity,
                quarantinedAtMillis = System.currentTimeMillis()
            )
            saveItems(listItems() + item)
            item
        }
    }

    @Synchronized
    fun restoreItem(item: QuarantineItem): Result<File> {
        val qFile = File(quarantineDir, item.quarantineFileName)
        if (!qFile.exists()) {
            return Result.failure(IllegalStateException("Quarantined payload file is missing."))
        }
        return runCatching {
            val destination = File(item.originalPath)
            destination.parentFile?.mkdirs()
            val safeTarget = if (destination.exists()) {
                val base = destination.nameWithoutExtension
                val ext = destination.extension
                val suffix = if (ext.isNotEmpty()) ".$ext" else ""
                File(destination.parentFile, "${base}_restored_${System.currentTimeMillis()}$suffix")
            } else {
                destination
            }

            if (!qFile.renameTo(safeTarget)) {
                qFile.inputStream().use { input ->
                    safeTarget.outputStream().use { output -> input.copyTo(output) }
                }
                qFile.delete()
            }
            saveItems(listItems().filterNot { it.id == item.id })
            safeTarget
        }
    }

    @Synchronized
    fun deleteItem(item: QuarantineItem): Boolean {
        val qFile = File(quarantineDir, item.quarantineFileName)
        val deleted = if (qFile.exists()) qFile.delete() else true
        saveItems(listItems().filterNot { it.id == item.id })
        return deleted
    }

    private fun saveItems(items: List<QuarantineItem>) {
        val array = JSONArray()
        for (item in items) {
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("originalName", item.originalName)
                    put("originalPath", item.originalPath)
                    put("quarantineFileName", item.quarantineFileName)
                    put("sha256", item.sha256)
                    put("sizeBytes", item.sizeBytes)
                    put("threatTitle", item.threatTitle)
                    put("severity", item.severity.name)
                    put("quarantinedAtMillis", item.quarantinedAtMillis)
                }
            )
        }
        indexFile.writeText(array.toString(2))
    }
}
