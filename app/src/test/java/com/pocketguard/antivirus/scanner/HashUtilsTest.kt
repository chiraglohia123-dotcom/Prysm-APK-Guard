package com.pocketguard.antivirus.scanner

import com.pocketguard.antivirus.model.FileType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.security.SecureRandom

class HashUtilsTest {

    @Test
    fun `eicar test string matches official sha256 and md5`() {
        val eicarBytes = HashUtils.buildEicarTestString().toByteArray(Charsets.US_ASCII)
        val stats = HashUtils.analyzeStream(ByteArrayInputStream(eicarBytes))
        assertEquals(
            "275a021bbfb6489e54d471899f7db9d1663fc695ec2fe2a2c4538aabf651fd0f",
            stats.sha256
        )
        assertEquals("44d88612fea8a8f36de82e1278abb02f", stats.md5)
        assertTrue(stats.containsEicarMarker)
    }

    @Test
    fun `entropy distinguishes constant bytes from random bytes`() {
        val constant = ByteArray(4096) { 0x41 }
        val random = ByteArray(16384).also { SecureRandom().nextBytes(it) }
        assertEquals(0.0, HashUtils.computeEntropy(constant), 0.001)
        assertTrue(HashUtils.computeEntropy(random) > 7.8)
    }

    @Test
    fun `detectFileType recognizes magic bytes accurately`() {
        assertEquals(FileType.ELF, HashUtils.detectFileType(byteArrayOf(0x7F, 0x45, 0x4C, 0x46, 0x02), "lib.so"))
        assertEquals(FileType.DEX, HashUtils.detectFileType("dex\n035\u0000".toByteArray(), "classes.dex"))
        assertEquals(FileType.PE_EXE, HashUtils.detectFileType(byteArrayOf(0x4D, 0x5A, 0x90.toByte(), 0x00), "setup.exe"))
        assertEquals(FileType.PDF, HashUtils.detectFileType("%PDF-1.7".toByteArray(), "doc.pdf"))
        assertEquals(FileType.PNG, HashUtils.detectFileType(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47), "img.png"))
        assertEquals(FileType.JPEG, HashUtils.detectFileType(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte()), "img.jpg"))
        assertEquals(FileType.SHELL_SCRIPT, HashUtils.detectFileType("#!/system/bin/sh\necho hi".toByteArray(), "run.sh"))
        assertEquals(FileType.APK, HashUtils.detectFileType(byteArrayOf(0x50, 0x4B, 0x03, 0x04), "app.apk"))
        assertEquals(FileType.ZIP, HashUtils.detectFileType(byteArrayOf(0x50, 0x4B, 0x03, 0x04), "archive.zip"))
    }
}
