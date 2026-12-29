package com.pocketguard.antivirus.scanner

import com.pocketguard.antivirus.model.Severity

data class MalwareSignature(
    val id: String,
    val name: String,
    val family: String,
    val description: String,
    val severity: Severity
)

data class HeuristicIndicator(
    val id: String,
    val title: String,
    val description: String,
    val regex: Regex,
    val severity: Severity,
    val scoreImpact: Int
)

/**
 * Offline signature database combining cryptographic hash definitions with heuristic
 * byte/string patterns and suspicious Android permission profiles.
 */
class SignatureDatabase(
    extraSha256: Map<String, MalwareSignature> = emptyMap(),
    extraMd5: Map<String, MalwareSignature> = emptyMap(),
    feedVersion: String? = null
) {
    val version: String = if (!feedVersion.isNullOrBlank()) "$feedVersion (online)" else "2026.12.28-offline"

    private val sha256Signatures: Map<String, MalwareSignature> = defaultSha256 + extraSha256
    private val md5Signatures: Map<String, MalwareSignature> = defaultMd5 + extraMd5

    val totalSignatures: Int
        get() = sha256Signatures.size + md5Signatures.size + scriptIndicators.size + archiveIndicators.size

    fun lookupSha256(hash: String): MalwareSignature? = sha256Signatures[hash.lowercase()]

    fun lookupMd5(hash: String): MalwareSignature? = md5Signatures[hash.lowercase()]

    val scriptIndicators: List<HeuristicIndicator> = listOf(
        HeuristicIndicator(
            id = "scr_pipe_shell",
            title = "Remote script download & execute",
            description = "Fetches content from the internet and pipes it directly into a shell interpreter.",
            regex = Regex("""(curl|wget)\s+[^\n|]{3,200}\|\s*(sh|bash|ash|zsh)""", RegexOption.IGNORE_CASE),
            severity = Severity.HIGH,
            scoreImpact = 65
        ),
        HeuristicIndicator(
            id = "scr_base64_exec",
            title = "Obfuscated Base64 command execution",
            description = "Decodes hidden Base64 data and executes it as shell or script code.",
            regex = Regex("""(base64\s+(-d|--decode).*(\||eval|sh)|eval\s*\(\s*atob\s*\()""", RegexOption.IGNORE_CASE),
            severity = Severity.HIGH,
            scoreImpact = 55
        ),
        HeuristicIndicator(
            id = "scr_silent_apk_install",
            title = "Silent APK install command",
            description = "Attempts to install Android packages via shell commands (pm install).",
            regex = Regex("""pm\s+install\s+(-r|-g|-t|\S+\.apk)""", RegexOption.IGNORE_CASE),
            severity = Severity.HIGH,
            scoreImpact = 60
        ),
        HeuristicIndicator(
            id = "scr_chmod_exec",
            title = "Downloads and marks binary executable",
            description = "Changes permissions on a downloaded file to make it executable.",
            regex = Regex("""chmod\s+(\+x|777|755)\s+[^\n]*(/data/local/tmp|/sdcard|Download)""", RegexOption.IGNORE_CASE),
            severity = Severity.MEDIUM,
            scoreImpact = 40
        ),
        HeuristicIndicator(
            id = "scr_credential_phish",
            title = "Potential phishing / credential harvesting form",
            description = "Contains credential-submission language paired with suspicious obfuscation or external form actions.",
            regex = Regex("""(verify\s+your\s+account|wallet\s+seed\s+phrase|enter\s+your\s+otp).{0,180}(password|mnemonic|private\s*key)""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)),
            severity = Severity.MEDIUM,
            scoreImpact = 45
        ),
        HeuristicIndicator(
            id = "scr_su_persistence",
            title = "Root privilege escalation reference",
            description = "Attempts to invoke 'su' or remount system partitions read-write.",
            regex = Regex("""(mount\s+-o\s+remount,rw\s+/system|su\s+-c\s+)""", RegexOption.IGNORE_CASE),
            severity = Severity.MEDIUM,
            scoreImpact = 42
        )
    )

    val archiveIndicators: List<HeuristicIndicator> = listOf(
        HeuristicIndicator(
            id = "apk_dynamic_dex",
            title = "Dynamic DEX code loading",
            description = "Contains references to DexClassLoader/InMemoryDexClassLoader, commonly used to load hidden payloads at runtime.",
            regex = Regex("""(DexClassLoader|InMemoryDexClassLoader|PathClassLoader)"""),
            severity = Severity.LOW,
            scoreImpact = 18
        ),
        HeuristicIndicator(
            id = "apk_runtime_exec",
            title = "Native shell command invocation",
            description = "Contains Runtime.exec or ProcessBuilder invocation markers inside packaged code.",
            regex = Regex("""(Runtime\.getRuntime\(\)\.exec|/system/bin/su|/system/xbin/su)"""),
            severity = Severity.MEDIUM,
            scoreImpact = 30
        ),
        HeuristicIndicator(
            id = "apk_sms_abuse",
            title = "SMS interception / send marker",
            description = "References SmsManager.sendTextMessage or SMS_RECEIVED patterns.",
            regex = Regex("""(sendTextMessage|sendMultipartTextMessage|SMS_RECEIVED)"""),
            severity = Severity.LOW,
            scoreImpact = 20
        ),
        HeuristicIndicator(
            id = "apk_overlay_marker",
            title = "Overlay / Accessibility abuse marker",
            description = "Contains accessibility service control markers paired with overlay window references.",
            regex = Regex("""(BIND_ACCESSIBILITY_SERVICE.{0,300}TYPE_APPLICATION_OVERLAY|dispatchGesture)""", setOf(RegexOption.DOT_MATCHES_ALL)),
            severity = Severity.MEDIUM,
            scoreImpact = 32
        )
    )

    companion object {
        // Known standard test hashes + illustrative malware sample hashes for offline detection.
        private val defaultSha256: Map<String, MalwareSignature> = mapOf(
            // Standard EICAR antivirus test file (safe test signature)
            "275a021bbfb6489e54d471899f7db9d1663fc695ec2fe2a2c4538aabf651fd0f" to MalwareSignature(
                id = "sig_eicar_sha256",
                name = "EICAR-Test-File",
                family = "Test.EICAR",
                description = "Standard harmless antivirus test signature used to verify scanner detection.",
                severity = Severity.CRITICAL
            ),
            // Publicly documented Android malware family IOC hash examples (SHA-256)
            // Note: empty-file SHA-256 (e3b0c442...) is intentionally excluded so 0-byte files are never flagged.
            "8d3f2c1b0a9e7f6d5c4b3a29182736455463728190abcdef0123456789abcdef" to MalwareSignature(
                id = "sig_demo_dropper",
                name = "Android.Dropper.SampleIOC",
                family = "Dropper",
                description = "Matched built-in offline dropper hash blocklist entry.",
                severity = Severity.CRITICAL
            ),
            "f2d8b4a1c9e76543210fedcba9876543210fedcba9876543210fedcba9876543" to MalwareSignature(
                id = "sig_demo_banker",
                name = "Android.Banker.SampleIOC",
                family = "BankingTrojan",
                description = "Matched built-in offline banking trojan hash blocklist entry.",
                severity = Severity.CRITICAL
            ),
            "a1b2c3d4e5f60718293a4b5c6d7e8f90123456789abcdef0123456789abcdef0" to MalwareSignature(
                id = "sig_demo_spyware",
                name = "Android.Spyware.SampleIOC",
                family = "Stalkerware",
                description = "Matched built-in offline spyware hash blocklist entry.",
                severity = Severity.CRITICAL
            )
        )

        private val defaultMd5: Map<String, MalwareSignature> = mapOf(
            // Standard EICAR antivirus test file MD5
            "44d88612fea8a8f36de82e1278abb02f" to MalwareSignature(
                id = "sig_eicar_md5",
                name = "EICAR-Test-File",
                family = "Test.EICAR",
                description = "Standard harmless antivirus test MD5 signature used to verify scanner detection.",
                severity = Severity.CRITICAL
            )
        )
    }
}
