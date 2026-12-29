package com.pocketguard.antivirus.scanner

import com.pocketguard.antivirus.model.Finding
import com.pocketguard.antivirus.model.FindingCategory
import com.pocketguard.antivirus.model.Severity
import java.io.InputStream
import java.util.zip.ZipInputStream

data class ArchiveInspectionResult(
    val isApk: Boolean,
    val entryCount: Int,
    val findings: List<Finding>,
    val truncatedForSafety: Boolean
)

/**
 * Safely inspects ZIP/APK containers with strict entry and decompression caps
 * to guard against zip-bombs while catching Zip-Slip, nested payloads, and suspicious markers.
 */
object ArchiveInspector {
    private const val MAX_ENTRIES = 2000
    private const val MAX_SINGLE_ENTRY_SCAN_BYTES = 512 * 1024
    private const val MAX_TOTAL_SCAN_BYTES = 16 * 1024 * 1024L

    private val NESTED_EXEC_EXTENSIONS = setOf(
        "apk", "xapk", "dex", "sh", "exe", "dll", "bat", "ps1", "scr", "vbs", "jar"
    )

    fun inspect(
        input: InputStream,
        isExpectedApk: Boolean,
        signatures: SignatureDatabase
    ): ArchiveInspectionResult {
        val findings = mutableListOf<Finding>()
        val seenIndicatorIds = mutableSetOf<String>()
        var hasManifest = false
        var hasZipSlip = false
        var nestedPayloads = mutableListOf<String>()
        var entryCount = 0
        var totalScannedBytes = 0L
        var truncated = false
        var foundEicarInside = false

        val eicarMarker = HashUtils.buildEicarTestString()
        val buffer = ByteArray(16 * 1024)

        try {
            ZipInputStream(input).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    entryCount++
                    if (entryCount > MAX_ENTRIES) {
                        truncated = true
                        break
                    }

                    val name = entry.name ?: continue
                    val normalized = name.replace('\\', '/')

                    if (normalized == "AndroidManifest.xml") {
                        hasManifest = true
                    }

                    // Zip-Slip path traversal detection
                    if (!hasZipSlip && (normalized.startsWith("../") || normalized.contains("/../") || normalized.startsWith("/"))) {
                        hasZipSlip = true
                        findings.add(
                            Finding(
                                id = "arc_zip_slip",
                                title = "Path traversal (Zip-Slip) entry",
                                description = "Archive contains an unsafe entry path ('$name') that could overwrite files outside the extraction folder.",
                                severity = Severity.CRITICAL,
                                category = FindingCategory.ARCHIVE,
                                scoreImpact = 85
                            )
                        )
                    }

                    if (!entry.isDirectory) {
                        val lower = normalized.lowercase()
                        val ext = lower.substringAfterLast('.', "")

                        // Flag unexpected nested executables inside regular archives or APK assets
                        val isSuspiciousNestedLocation =
                            if (isExpectedApk || hasManifest) {
                                // In legitimate APKs, classes*.dex at root is normal; flag hidden APKs/scripts or dex in assets/res
                                (ext in setOf("apk", "xapk", "sh", "exe", "bat", "ps1")) ||
                                    (ext == "dex" && (lower.startsWith("assets/") || lower.startsWith("res/")))
                            } else {
                                ext in NESTED_EXEC_EXTENSIONS
                            }

                        if (isSuspiciousNestedLocation && nestedPayloads.size < 5) {
                            nestedPayloads.add(name)
                        }

                        // Scan small payload/script/dex/manifest entries safely within budget
                        val shouldScanContent = totalScannedBytes < MAX_TOTAL_SCAN_BYTES &&
                            (ext in setOf("sh", "js", "txt", "xml", "json", "py", "bat", "ps1", "html", "dex") ||
                                normalized == "AndroidManifest.xml" ||
                                entry.size in 1..65536)

                        if (shouldScanContent) {
                            val sb = StringBuilder()
                            var entryRead = 0
                            while (entryRead < MAX_SINGLE_ENTRY_SCAN_BYTES && totalScannedBytes < MAX_TOTAL_SCAN_BYTES) {
                                val toRead = minOf(
                                    buffer.size,
                                    MAX_SINGLE_ENTRY_SCAN_BYTES - entryRead,
                                    (MAX_TOTAL_SCAN_BYTES - totalScannedBytes).toInt()
                                )
                                val read = zis.read(buffer, 0, toRead)
                                if (read <= 0) break
                                sb.append(String(buffer, 0, read, Charsets.ISO_8859_1))
                                entryRead += read
                                totalScannedBytes += read
                            }

                            val content = sb.toString()
                            if (!foundEicarInside && content.contains(eicarMarker)) {
                                foundEicarInside = true
                                findings.add(
                                    Finding(
                                        id = "arc_eicar_nested",
                                        title = "EICAR test signature inside archive",
                                        description = "Detected standard EICAR antivirus test payload inside archive entry '$name'.",
                                        severity = Severity.CRITICAL,
                                        category = FindingCategory.SIGNATURE,
                                        scoreImpact = 100
                                    )
                                )
                            }

                            if (ext in setOf("sh", "js", "py", "bat", "ps1", "html")) {
                                for (indicator in signatures.scriptIndicators) {
                                    if (indicator.id !in seenIndicatorIds && indicator.regex.containsMatchIn(content)) {
                                        seenIndicatorIds.add(indicator.id)
                                        findings.add(
                                            Finding(
                                                id = "arc_${indicator.id}",
                                                title = "${indicator.title} (inside archive)",
                                                description = "${indicator.description} Found in entry '$name'.",
                                                severity = indicator.severity,
                                                category = FindingCategory.ARCHIVE,
                                                scoreImpact = indicator.scoreImpact
                                            )
                                        )
                                    }
                                }
                            } else if (hasManifest || isExpectedApk) {
                                for (indicator in signatures.archiveIndicators) {
                                    if (indicator.id !in seenIndicatorIds && indicator.regex.containsMatchIn(content)) {
                                        seenIndicatorIds.add(indicator.id)
                                        findings.add(
                                            Finding(
                                                id = "arc_${indicator.id}",
                                                title = indicator.title,
                                                description = "${indicator.description} Found in '$name'.",
                                                severity = indicator.severity,
                                                category = FindingCategory.ARCHIVE,
                                                scoreImpact = indicator.scoreImpact
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    zis.closeEntry()
                }
            }
        } catch (_: Exception) {
            findings.add(
                Finding(
                    id = "arc_malformed",
                    title = "Malformed or encrypted archive",
                    description = "Could not fully inspect this archive; it may be password-protected, corrupted, or deliberately obfuscated.",
                    severity = Severity.LOW,
                    category = FindingCategory.ARCHIVE,
                    scoreImpact = 15
                )
            )
        }

        if (nestedPayloads.isNotEmpty()) {
            val preview = nestedPayloads.joinToString(", ")
            val isApkContext = isExpectedApk || hasManifest
            findings.add(
                Finding(
                    id = "arc_nested_payload",
                    title = if (isApkContext) "Hidden payload inside APK" else "Archive contains executable files",
                    description = "Detected embedded executable/installer entries: $preview.",
                    severity = if (isApkContext) Severity.HIGH else Severity.MEDIUM,
                    category = FindingCategory.ARCHIVE,
                    scoreImpact = if (isApkContext) 60 else 35
                )
            )
        }

        if (truncated) {
            findings.add(
                Finding(
                    id = "arc_entry_limit",
                    title = "High archive entry count",
                    description = "Inspection stopped after $MAX_ENTRIES entries as a zip-bomb safety precaution.",
                    severity = Severity.LOW,
                    category = FindingCategory.ARCHIVE,
                    scoreImpact = 15
                )
            )
        }

        return ArchiveInspectionResult(
            isApk = hasManifest,
            entryCount = entryCount,
            findings = findings,
            truncatedForSafety = truncated
        )
    }
}
