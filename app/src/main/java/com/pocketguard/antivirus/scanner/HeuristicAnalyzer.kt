package com.pocketguard.antivirus.scanner

import com.pocketguard.antivirus.model.FileScanResult
import com.pocketguard.antivirus.model.FileType
import com.pocketguard.antivirus.model.Finding
import com.pocketguard.antivirus.model.FindingCategory
import com.pocketguard.antivirus.model.ScannerSettings
import com.pocketguard.antivirus.model.Severity
import java.io.InputStream
import java.util.UUID

/**
 * Pure Kotlin/JVM malware analyzer combining cryptographic signature lookups
 * with multi-signal heuristic analysis (magic-byte spoofing, double extensions,
 * Shannon entropy, script obfuscation/droppers, and safe archive/APK inspection).
 */
class HeuristicAnalyzer(
    private val signatures: SignatureDatabase = SignatureDatabase()
) {
    private val executableExtensions = setOf(
        "apk", "xapk", "apks", "dex", "so", "sh", "bash", "exe", "dll", "bat", "cmd", "ps1", "vbs", "scr", "jar"
    )
    private val scriptExtensions = setOf(
        "sh", "bash", "js", "mjs", "py", "ps1", "bat", "cmd", "vbs", "html", "htm", "txt"
    )
    private val benignDocumentMediaExtensions = setOf(
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
        "jpg", "jpeg", "png", "gif", "webp", "bmp", "mp3", "mp4", "mov", "avi", "wav", "txt", "csv"
    )
    private val decoyExtensions = setOf(
        "pdf", "doc", "docx", "xls", "xlsx", "jpg", "jpeg", "png", "gif", "webp", "mp3", "mp4", "txt", "csv"
    )

    fun analyze(
        fileName: String,
        displayPath: String,
        primaryStreamProvider: () -> InputStream,
        archiveStreamProvider: (() -> InputStream)? = primaryStreamProvider,
        filePath: String? = null,
        contentUri: String? = null,
        settings: ScannerSettings = ScannerSettings(),
        nowMillis: Long = System.currentTimeMillis()
    ): FileScanResult {
        val stats = primaryStreamProvider().use { input ->
            HashUtils.analyzeStream(input, captureTextSample = true)
        }

        val lowerName = fileName.lowercase()
        val claimedExtension = lowerName.substringAfterLast('.', "")
        val findings = mutableListOf<Finding>()

        // 1. Exact cryptographic signature match (SHA-256 / MD5)
        val shaMatch = signatures.lookupSha256(stats.sha256)
        val md5Match = if (shaMatch == null) signatures.lookupMd5(stats.md5) else null
        val matchedSig = shaMatch ?: md5Match
        if (matchedSig != null) {
            findings.add(
                Finding(
                    id = matchedSig.id,
                    title = "Signature match: ${matchedSig.name}",
                    description = matchedSig.description,
                    severity = matchedSig.severity,
                    category = FindingCategory.SIGNATURE,
                    scoreImpact = 100
                )
            )
        } else if (stats.containsEicarMarker) {
            findings.add(
                Finding(
                    id = "sig_eicar_inline",
                    title = "Signature match: EICAR-Test-File",
                    description = "Contains the standard harmless EICAR antivirus test string.",
                    severity = Severity.CRITICAL,
                    category = FindingCategory.SIGNATURE,
                    scoreImpact = 100
                )
            )
        }

        // 2. Magic-byte file type detection
        var detectedType = HashUtils.detectFileType(stats.headerBytes, fileName)

        // 3. Safe archive / APK deep inspection
        if (settings.deepArchiveInspection &&
            archiveStreamProvider != null &&
            (detectedType == FileType.ZIP || detectedType == FileType.APK || claimedExtension in setOf("zip", "apk", "xapk", "jar"))
        ) {
            val archiveResult = archiveStreamProvider().use { stream ->
                ArchiveInspector.inspect(
                    input = stream,
                    isExpectedApk = claimedExtension in setOf("apk", "xapk", "apks"),
                    signatures = signatures
                )
            }
            if (archiveResult.isApk) {
                detectedType = FileType.APK
            }
            findings.addAll(archiveResult.findings)
        }

        // 4. Disguised / spoofed file type detection
        val isClaimedBenign = claimedExtension in benignDocumentMediaExtensions
        if (isClaimedBenign && detectedType.isExecutableLike) {
            findings.add(
                Finding(
                    id = "heur_spoofed_exec",
                    title = "Disguised executable file",
                    description = "File claims to be .$claimedExtension, but its header matches ${detectedType.label}. Attackers often disguise malware as documents or photos.",
                    severity = Severity.CRITICAL,
                    category = FindingCategory.SPOOFED_TYPE,
                    scoreImpact = 85
                )
            )
        } else if (claimedExtension == "pdf" && detectedType == FileType.ZIP) {
            findings.add(
                Finding(
                    id = "heur_spoofed_pdf_zip",
                    title = "Extension mismatch (PDF vs ZIP)",
                    description = "File is named .pdf but actually contains a ZIP archive.",
                    severity = Severity.MEDIUM,
                    category = FindingCategory.SPOOFED_TYPE,
                    scoreImpact = 40
                )
            )
        }

        // 5. Double extension attack detection (e.g., invoice.pdf.apk)
        val parts = lowerName.split('.').filter { it.isNotBlank() }
        if (parts.size >= 3) {
            val lastExt = parts.last()
            val prevExt = parts[parts.size - 2]
            if (lastExt in executableExtensions && prevExt in decoyExtensions) {
                findings.add(
                    Finding(
                        id = "heur_double_ext",
                        title = "Double extension deception",
                        description = "Filename hides a .$lastExt executable behind a decoy .$prevExt extension.",
                        severity = Severity.HIGH,
                        category = FindingCategory.DOUBLE_EXTENSION,
                        scoreImpact = 70
                    )
                )
            }
        }

        // 6. Executable / sideloaded installer notice
        if (claimedExtension in setOf("apk", "xapk", "apks") || detectedType == FileType.APK) {
            findings.add(
                Finding(
                    id = "heur_sideload_apk",
                    title = "Sideloaded Android installer",
                    description = "Installing APKs from downloads bypasses app store review. Only install packages from trusted developers.",
                    severity = if (settings.strictSideloadWarnings) Severity.MEDIUM else Severity.LOW,
                    category = FindingCategory.EXECUTABLE,
                    scoreImpact = if (settings.strictSideloadWarnings) 35 else 15
                )
            )
        } else if (detectedType in setOf(FileType.DEX, FileType.ELF, FileType.PE_EXE, FileType.SHELL_SCRIPT) &&
            findings.none { it.id == "heur_spoofed_exec" }
        ) {
            findings.add(
                Finding(
                    id = "heur_raw_exec",
                    title = "Standalone executable detected",
                    description = "Detected ${detectedType.label} in user storage. Verify you expected this file before running or opening it.",
                    severity = Severity.MEDIUM,
                    category = FindingCategory.EXECUTABLE,
                    scoreImpact = 38
                )
            )
        }

        // 7. Script heuristic inspection (shell, JS, Python, HTML, plain text)
        if ((claimedExtension in scriptExtensions || detectedType == FileType.SHELL_SCRIPT || detectedType == FileType.TEXT) &&
            stats.sampleText.isNotEmpty()
        ) {
            for (indicator in signatures.scriptIndicators) {
                if (indicator.regex.containsMatchIn(stats.sampleText)) {
                    findings.add(
                        Finding(
                            id = indicator.id,
                            title = indicator.title,
                            description = indicator.description,
                            severity = indicator.severity,
                            category = FindingCategory.SCRIPT,
                            scoreImpact = indicator.scoreImpact
                        )
                    )
                }
            }
        }

        // 8. Shannon entropy check (detects packed/encrypted non-media payloads)
        val shouldEvaluateEntropy = stats.totalBytes >= 4096 &&
            !detectedType.isCompressedContainer &&
            detectedType !in setOf(FileType.JPEG, FileType.PNG, FileType.GIF, FileType.MP4, FileType.PDF) &&
            claimedExtension !in setOf("jpg", "jpeg", "png", "gif", "webp", "mp3", "mp4", "mov", "avi", "gz", "xz", "7z", "rar", "zip")

        if (shouldEvaluateEntropy && stats.entropy >= 7.55) {
            val isExecContext = detectedType.isExecutableLike || claimedExtension in executableExtensions
            findings.add(
                Finding(
                    id = "heur_high_entropy",
                    title = "High entropy (possible packer/encryption)",
                    description = "Byte randomness is ${String.format("%.2f", stats.entropy)} bits/byte, which can indicate an encrypted, packed, or obfuscated payload.",
                    severity = if (isExecContext) Severity.MEDIUM else Severity.LOW,
                    category = FindingCategory.ENTROPY,
                    scoreImpact = if (isExecContext) 30 else 18
                )
            )
        }

        // Compute bounded risk score 0..100
        val totalScore = findings.sumOf { it.scoreImpact }.coerceIn(0, 100)
        val severity = when {
            findings.any { it.severity == Severity.CRITICAL && it.category == FindingCategory.SIGNATURE } -> Severity.CRITICAL
            else -> Severity.fromScore(totalScore)
        }

        return FileScanResult(
            id = UUID.randomUUID().toString(),
            fileName = fileName,
            displayPath = displayPath,
            filePath = filePath,
            contentUri = contentUri,
            sizeBytes = stats.totalBytes,
            sha256 = stats.sha256,
            md5 = stats.md5,
            detectedType = detectedType,
            claimedExtension = claimedExtension,
            entropy = stats.entropy,
            riskScore = totalScore,
            severity = severity,
            findings = findings.sortedByDescending { it.severity.rank },
            scannedAtMillis = nowMillis
        )
    }
}
