package com.pocketguard.antivirus.scanner

import com.pocketguard.antivirus.model.Severity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhishingCheckerTest {

    @Test
    fun `official https banking domain scores clean`() {
        val result = PhishingChecker.analyze("https://www.hdfcbank.com/personal")
        assertEquals(Severity.CLEAN, result.severity)
        assertEquals(0, result.riskScore)
    }

    @Test
    fun `sbi kyc phishing link on risky tld scores critical`() {
        val result = PhishingChecker.analyze("http://sbi-kyc-verify.xyz/login?otp=1")
        assertEquals(Severity.CRITICAL, result.severity)
        assertTrue(result.findings.any { it.id == "url_brand_spoof" })
        assertTrue(result.findings.any { it.id == "url_http" })
        assertTrue(result.findings.any { it.id == "url_risky_tld" })
    }

    @Test
    fun `raw ip host with direct apk link flagged high`() {
        val result = PhishingChecker.analyze("https://192.168.10.25/update.apk")
        assertTrue(result.riskScore >= 80)
        assertTrue(result.findings.any { it.id == "url_ip_host" })
        assertTrue(result.findings.any { it.id == "url_direct_apk" })
    }

    @Test
    fun `punycode and at-trick deception detected`() {
        val puny = PhishingChecker.analyze("https://xn--gogle-yqa.com/signin")
        assertTrue(puny.findings.any { it.id == "url_punycode" })

        val atTrick = PhishingChecker.analyze("https://google.com@evil-login.top/account")
        assertTrue(atTrick.findings.any { it.id == "url_at_trick" })
    }

    @Test
    fun `shortener link flagged medium`() {
        val result = PhishingChecker.analyze("https://bit.ly/3xFakeLink")
        assertTrue(result.riskScore >= 35)
        assertTrue(result.findings.any { it.id == "url_shortener" })
    }
}
