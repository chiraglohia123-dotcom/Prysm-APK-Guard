package com.pocketguard.antivirus.scanner

import com.pocketguard.antivirus.model.FileType
import java.io.InputStream
import java.security.MessageDigest
import kotlin.math.ln

data class StreamDigestStats(
    val sha256: String,
    val md5: String,
    val totalBytes: Long,
    val entropy: Double,
    val headerBytes: ByteArray,
    val sampleText: String,
    val containsEicarMarker: Boolean
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is StreamDigestStats) return false
        return sha256 == other.sha256 &&
            md5 == other.md5 &&
            totalBytes == other.totalBytes &&
            entropy == other.entropy &&
            headerBytes.contentEquals(other.headerBytes) &&
            sampleText == other.sampleText &&
            containsEicarMarker == other.containsEicarMarker
    }

    override fun hashCode(): Int {
        var result = sha256.hashCode()
        result = 31 * result + md5.hashCode()
        result = 31 * result + totalBytes.hashCode()
        result = 31 * result + entropy.hashCode()
        result = 31 * result + headerBytes.contentHashCode()
        result = 31 * result + sampleText.hashCode()
        result = 31 * result + containsEicarMarker.hashCode()
        return result
    }
}

object HashUtils {
    private const val BUFFER_SIZE = 64 * 1024
    private const val HEADER_CAPTURE_SIZE = 64
    private const val SAMPLE_TEXT_LIMIT = 128 * 1024

    /**
     * Builds the standard EICAR antivirus test string at runtime so source repositories
     * are not flagged by desktop antivirus scanners while keeping live self-tests accurate.
     */
    fun buildEicarTestString(): String {
        val partA = "X5O!P%@AP[4\\PZX54(P^)7CC)7}"
        val partB = "\$EICAR-STANDARD-ANTIVIRUS-TEST-FILE!\$H+H*"
        return partA + partB
    }

    fun analyzeStream(
        input: InputStream,
        captureTextSample: Boolean = true,
        maxBytesToRead: Long = Long.MAX_VALUE
    ): StreamDigestStats {
        val sha256Digest = MessageDigest.getInstance("SHA-256")
        val md5Digest = MessageDigest.getInstance("MD5")
        val byteCounts = LongArray(256)
        val buffer = ByteArray(BUFFER_SIZE)
        val header = ByteArray(HEADER_CAPTURE_SIZE)
        var headerLen = 0
        var totalBytes = 0L

        val textSampleBuilder = if (captureTextSample) StringBuilder() else null
        var textSampleBytes = 0
        val eicarMarker = buildEicarTestString()
        var containsEicar = false
        var rollingTail = ""

        while (totalBytes < maxBytesToRead) {
            val allowed = minOf(buffer.size.toLong(), maxBytesToRead - totalBytes).toInt()
            val read = input.read(buffer, 0, allowed)
            if (read <= 0) break

            sha256Digest.update(buffer, 0, read)
            md5Digest.update(buffer, 0, read)

            if (headerLen < HEADER_CAPTURE_SIZE) {
                val toCopy = minOf(HEADER_CAPTURE_SIZE - headerLen, read)
                System.arraycopy(buffer, 0, header, headerLen, toCopy)
                headerLen += toCopy
            }

            for (i in 0 until read) {
                byteCounts[buffer[i].toInt() and 0xFF]++
            }

            if (textSampleBuilder != null && textSampleBytes < SAMPLE_TEXT_LIMIT) {
                val copyLen = minOf(read, SAMPLE_TEXT_LIMIT - textSampleBytes)
                textSampleBuilder.append(String(buffer, 0, copyLen, Charsets.ISO_8859_1))
                textSampleBytes += copyLen
            }

            if (!containsEicar && totalBytes < 4 * 1024 * 1024) {
                val chunk = String(buffer, 0, minOf(read, 8192), Charsets.ISO_8859_1)
                val searchWindow = rollingTail + chunk
                if (searchWindow.contains(eicarMarker)) {
                    containsEicar = true
                }
                rollingTail = searchWindow.takeLast(eicarMarker.length)
            }

            totalBytes += read
        }

        return StreamDigestStats(
            sha256 = sha256Digest.digest().toHex(),
            md5 = md5Digest.digest().toHex(),
            totalBytes = totalBytes,
            entropy = computeEntropy(byteCounts, totalBytes),
            headerBytes = header.copyOf(headerLen),
            sampleText = textSampleBuilder?.toString() ?: "",
            containsEicarMarker = containsEicar
        )
    }

    fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).toHex()

    fun sha256Stream(input: InputStream): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(BUFFER_SIZE)
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            digest.update(buffer, 0, read)
        }
        return digest.digest().toHex()
    }

    fun computeEntropy(byteCounts: LongArray, totalBytes: Long): Double {
        if (totalBytes <= 0L) return 0.0
        var entropy = 0.0
        val total = totalBytes.toDouble()
        for (count in byteCounts) {
            if (count > 0L) {
                val p = count.toDouble() / total
                entropy -= p * (ln(p) / ln(2.0))
            }
        }
        return entropy.coerceIn(0.0, 8.0)
    }

    fun computeEntropy(bytes: ByteArray): Double {
        val counts = LongArray(256)
        for (b in bytes) {
            counts[b.toInt() and 0xFF]++
        }
        return computeEntropy(counts, bytes.size.toLong())
    }

    fun detectFileType(header: ByteArray, fileName: String, hasManifestInside: Boolean = false): FileType {
        if (header.size >= 4) {
            // ELF: 7F 45 4C 46
            if (header[0] == 0x7F.toByte() &&
                header[1] == 0x45.toByte() &&
                header[2] == 0x4C.toByte() &&
                header[3] == 0x46.toByte()
            ) {
                return FileType.ELF
            }
            // DEX: "dex\n"
            if (header[0] == 'd'.code.toByte() &&
                header[1] == 'e'.code.toByte() &&
                header[2] == 'x'.code.toByte() &&
                header[3] == 0x0A.toByte()
            ) {
                return FileType.DEX
            }
            // ZIP / APK: 50 4B 03 04 (or empty/spanned variants)
            if (header[0] == 0x50.toByte() &&
                header[1] == 0x4B.toByte() &&
                (header[2] == 0x03.toByte() || header[2] == 0x05.toByte() || header[2] == 0x07.toByte()) &&
                (header[3] == 0x04.toByte() || header[3] == 0x06.toByte() || header[3] == 0x08.toByte())
            ) {
                val lower = fileName.lowercase()
                return if (hasManifestInside || lower.endsWith(".apk") || lower.endsWith(".xapk") || lower.endsWith(".apks")) {
                    FileType.APK
                } else {
                    FileType.ZIP
                }
            }
            // PDF: "%PDF"
            if (header[0] == 0x25.toByte() &&
                header[1] == 0x50.toByte() &&
                header[2] == 0x44.toByte() &&
                header[3] == 0x46.toByte()
            ) {
                return FileType.PDF
            }
            // PNG: 89 50 4E 47
            if (header[0] == 0x89.toByte() &&
                header[1] == 0x50.toByte() &&
                header[2] == 0x4E.toByte() &&
                header[3] == 0x47.toByte()
            ) {
                return FileType.PNG
            }
            // GIF: "GIF8"
            if (header[0] == 'G'.code.toByte() &&
                header[1] == 'I'.code.toByte() &&
                header[2] == 'F'.code.toByte() &&
                header[3] == '8'.code.toByte()
            ) {
                return FileType.GIF
            }
        }
        if (header.size >= 3) {
            // JPEG: FF D8 FF
            if (header[0] == 0xFF.toByte() &&
                header[1] == 0xD8.toByte() &&
                header[2] == 0xFF.toByte()
            ) {
                return FileType.JPEG
            }
        }
        if (header.size >= 2) {
            // PE / DOS MZ: 4D 5A
            if (header[0] == 0x4D.toByte() && header[1] == 0x5A.toByte()) {
                return FileType.PE_EXE
            }
            // Shebang script: "#!"
            if (header[0] == '#'.code.toByte() && header[1] == '!'.code.toByte()) {
                return FileType.SHELL_SCRIPT
            }
        }
        if (header.size >= 8) {
            // MP4 ftyp box at offset 4
            if (header[4] == 'f'.code.toByte() &&
                header[5] == 't'.code.toByte() &&
                header[6] == 'y'.code.toByte() &&
                header[7] == 'p'.code.toByte()
            ) {
                return FileType.MP4
            }
        }

        if (header.isNotEmpty() && isMostlyPrintableText(header)) {
            return FileType.TEXT
        }
        return FileType.UNKNOWN
    }

    private fun isMostlyPrintableText(bytes: ByteArray): Boolean {
        var printable = 0
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            if (v in 32..126 || v == 9 || v == 10 || v == 13) {
                printable++
            }
        }
        return printable.toDouble() / bytes.size >= 0.85
    }

    fun ByteArray.toHex(): String {
        val hexChars = CharArray(size * 2)
        val digits = "0123456789abcdef"
        for (i in indices) {
            val v = this[i].toInt() and 0xFF
            hexChars[i * 2] = digits[v ushr 4]
            hexChars[i * 2 + 1] = digits[v and 0x0F]
        }
        return String(hexChars)
    }
}
