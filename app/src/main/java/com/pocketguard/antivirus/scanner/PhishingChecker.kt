package com.pocketguard.antivirus.scanner

import com.pocketguard.antivirus.model.Finding
import com.pocketguard.antivirus.model.FindingCategory
import com.pocketguard.antivirus.model.Severity
import com.pocketguard.antivirus.model.UrlScanResult
import java.net.URI

/**
 * Pure Kotlin/JVM offline phishing & suspicious link analyzer.
 * Detects insecure HTTP, raw IP hosts, Punycode/homographs, URL shorteners,
 * risky TLDs, credential-masking `@` tricks, and banking/UPI/KYC spoofing lures.
 */
object PhishingChecker {
    private val IP_REGEX = Regex("""^(\d{1,3}\.){3}\d{1,3}$""")
    private val SHORTENERS = setOf(
        "bit.ly", "tinyurl.com", "t.co", "goo.gl", "rb.gy", "is.gd", "cutt.ly",
        "shorturl.at", "ow.ly", "tiny.cc", "buff.ly", "v.gd"
    )
    private val RISKY_TLDS = setOf(
        "zip", "mov", "top", "xyz", "click", "link", "tk", "ml", "ga", "cf", "gq",
        "rest", "surf", "loan", "work", "support", "kim", "buzz"
    )
    private val SPOOF_KEYWORDS = listOf(
        "kyc", "otp", "verify", "update-bank", "unlock", "refund", "reward",
        "gift", "prize", "lottery", "login", "signin", "wallet", "seed", "claim",
        "suspend", "urgent", "challan", "electricity", "courier", "parcel"
    )
    private val BRAND_TOKENS = listOf(
        "sbi", "hdfc", "icici", "axis", "kotak", "pnb", "upi", "paytm", "phonepe",
        "gpay", "bhim", "razorpay", "paypal", "amazon", "flipkart", "whatsapp",
        "google", "apple", "microsoft", "netflix", "telegram", "instagram"
    )
    private val OFFICIAL_DOMAINS = setOf(
        "sbi.co.in", "onlinesbi.sbi", "hdfcbank.com", "icicibank.com", "axisbank.com",
        "kotak.com", "pnbindia.in", "paytm.com", "phonepe.com", "paypal.com",
        "amazon.in", "amazon.com", "flipkart.com", "whatsapp.com", "google.com",
        "apple.com", "microsoft.com", "netflix.com", "telegram.org", "instagram.com",
        "github.com", "raw.githubusercontent.com"
    )

    fun analyze(rawInput: String): UrlScanResult {
        val trimmed = rawInput.trim()
        val withScheme = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else {
            "https://$trimmed"
        }

        val findings = mutableListOf<Finding>()
        val uri = runCatching { URI(withScheme) }.getOrNull()
        val scheme = uri?.scheme?.lowercase().orEmpty()
        val host = uri?.host?.lowercase()?.trimEnd('.').orEmpty()
        val pathAndQuery = ((uri?.path ?: "") + " " + (uri?.query ?: "")).lowercase()
        val fullLower = trimmed.lowercase()

        if (host.isEmpty()) {
            return UrlScanResult(
                inputUrl = trimmed,
                normalizedHost = "(invalid URL)",
                riskScore = 25,
                severity = Severity.LOW,
                findings = listOf(
                    Finding(
                        id = "url_malformed",
                        title = "Malformed or obfuscated URL",
                        description = "Could not cleanly parse a valid domain host from this link.",
                        severity = Severity.LOW,
                        category = FindingCategory.SCRIPT,
                        scoreImpact = 25
                    )
                )
            )
        }

        val isExplicitHttp = trimmed.startsWith("http://", ignoreCase = true) || scheme == "http"
        if (isExplicitHttp) {
            findings.add(
                Finding(
                    id = "url_http",
                    title = "Unencrypted HTTP connection",
                    description = "Uses plain HTTP instead of HTTPS. Avoid entering passwords, OTPs, or payment details.",
                    severity = Severity.MEDIUM,
                    category = FindingCategory.SCRIPT,
                    scoreImpact = 35
                )
            )
        }

        if (trimmed.contains("@") && (uri?.userInfo != null || fullLower.indexOf('@') < fullLower.indexOf('/', 8).let { if (it == -1) fullLower.length else it })) {
            findings.add(
                Finding(
                    id = "url_at_trick",
                    title = "Credential-masking '@' deception",
                    description = "Contains '@' before the real host, a classic trick to disguise the destination website.",
                    severity = Severity.HIGH,
                    category = FindingCategory.SPOOFED_TYPE,
                    scoreImpact = 65
                )
            )
        }

        if (IP_REGEX.matches(host) || host.startsWith("[")) {
            findings.add(
                Finding(
                    id = "url_ip_host",
                    title = "Direct IP address link",
                    description = "Links directly to a raw IP ($host) instead of a registered domain — commonly used for malware drops or phishing.",
                    severity = Severity.HIGH,
                    category = FindingCategory.SCRIPT,
                    scoreImpact = 60
                )
            )
        }

        if (host.contains("xn--")) {
            findings.add(
                Finding(
                    id = "url_punycode",
                    title = "Punycode / lookalike domain (IDN)",
                    description = "Contains 'xn--' encoded characters that can visually impersonate trusted websites.",
                    severity = Severity.HIGH,
                    category = FindingCategory.SPOOFED_TYPE,
                    scoreImpact = 60
                )
            )
        }

        if (host in SHORTENERS || SHORTENERS.any { host.endsWith(".$it") }) {
            findings.add(
                Finding(
                    id = "url_shortener",
                    title = "Shortened link hides destination",
                    description = "Link shorteners ($host) conceal the real target domain. Be cautious before opening.",
                    severity = Severity.MEDIUM,
                    category = FindingCategory.SCRIPT,
                    scoreImpact = 35
                )
            )
        }

        val tld = host.substringAfterLast('.', "")
        if (tld in RISKY_TLDS) {
            findings.add(
                Finding(
                    id = "url_risky_tld",
                    title = "High-risk domain extension (.$tld)",
                    description = "This top-level domain is frequently abused in phishing, scam, and APK dropper campaigns.",
                    severity = Severity.MEDIUM,
                    category = FindingCategory.SCRIPT,
                    scoreImpact = 30
                )
            )
        }

        val labels = host.split('.').filter { it.isNotBlank() }
        if (labels.size >= 4 && !IP_REGEX.matches(host)) {
            findings.add(
                Finding(
                    id = "url_subdomains",
                    title = "Excessive subdomains (${labels.size} levels)",
                    description = "Long subdomain chains are often used to squeeze trusted brand names before an attacker's domain.",
                    severity = Severity.LOW,
                    category = FindingCategory.SPOOFED_TYPE,
                    scoreImpact = 22
                )
            )
        }

        val isOfficialDomain = OFFICIAL_DOMAINS.any { host == it || host.endsWith(".$it") }
        val matchedBrand = if (!isOfficialDomain) BRAND_TOKENS.firstOrNull { host.contains(it) } else null
        val matchedLure = SPOOF_KEYWORDS.firstOrNull { host.contains(it) || pathAndQuery.contains(it) }

        if (matchedBrand != null && matchedLure != null) {
            findings.add(
                Finding(
                    id = "url_brand_spoof",
                    title = "Possible '$matchedBrand' impersonation scam",
                    description = "Domain '$host' references '$matchedBrand' alongside lure keyword '$matchedLure' but does not match an official domain.",
                    severity = Severity.CRITICAL,
                    category = FindingCategory.SPOOFED_TYPE,
                    scoreImpact = 85
                )
            )
        } else if (matchedBrand != null) {
            findings.add(
                Finding(
                    id = "url_brand_lookalike",
                    title = "Unofficial domain mentioning '$matchedBrand'",
                    description = "Verify carefully — '$host' contains '$matchedBrand' but is not on the built-in official domain list.",
                    severity = Severity.MEDIUM,
                    category = FindingCategory.SPOOFED_TYPE,
                    scoreImpact = 40
                )
            )
        } else if (matchedLure != null && !isOfficialDomain && (isExplicitHttp || tld in RISKY_TLDS)) {
            findings.add(
                Finding(
                    id = "url_lure_keyword",
                    title = "Suspicious lure keyword ('$matchedLure')",
                    description = "Combines urgent verification/reward wording with an untrusted link structure.",
                    severity = Severity.MEDIUM,
                    category = FindingCategory.SCRIPT,
                    scoreImpact = 28
                )
            )
        }

        if (pathAndQuery.contains(".apk") || pathAndQuery.contains(".xapk") || pathAndQuery.contains(".exe")) {
            findings.add(
                Finding(
                    id = "url_direct_apk",
                    title = "Direct installer/executable download",
                    description = "This link points straight to an installable APK or executable file. Scan it with Prysm APK Guard before opening.",
                    severity = Severity.MEDIUM,
                    category = FindingCategory.EXECUTABLE,
                    scoreImpact = 35
                )
            )
        }

        val score = findings.sumOf { it.scoreImpact }.coerceIn(0, 100)
        return UrlScanResult(
            inputUrl = trimmed,
            normalizedHost = host,
            riskScore = score,
            severity = Severity.fromScore(score),
            findings = findings.sortedByDescending { it.severity.rank }
        )
    }
}
