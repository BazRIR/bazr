package ir.bazr.tv.domain

import java.io.File
import java.security.MessageDigest

object Sha256Verifier {
    fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun matches(file: File, expectedHex: String?): Boolean {
        if (expectedHex.isNullOrBlank()) return true
        val actual = sha256Hex(file)
        return actual.equals(expectedHex.trim().removePrefix("sha256:"), ignoreCase = true)
    }

    fun parseDigestField(rawDigest: String?): String? {
        if (rawDigest.isNullOrBlank()) return null
        val cleaned = rawDigest.trim().lowercase()
        if (!cleaned.startsWith("sha256:")) return null
        val hex = cleaned.removePrefix("sha256:")
        return if (isValidSha256Hex(hex)) hex else null
    }

    /**
     * Parses a `.sha256` checksum asset (either `<hex>  <filename>`, `<hex> *<filename>`,
     * or bare `<hex>`). When [expectedFileName] is provided and lines include filenames,
     * matches the corresponding filename.
     */
    fun parseSha256File(content: String?, expectedFileName: String? = null): String? {
        if (content.isNullOrBlank()) return null
        val targetName = expectedFileName?.trim()?.substringAfterLast('/')?.lowercase().orEmpty()
        var firstBareOrFallback: String? = null

        for (rawLine in content.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            val parts = line.split(Regex("\\s+"), limit = 2)
            val candidateHex = parts[0].removePrefix("sha256:").lowercase()
            if (!isValidSha256Hex(candidateHex)) continue

            if (parts.size == 1) {
                if (firstBareOrFallback == null) firstBareOrFallback = candidateHex
                continue
            }

            val entryName = parts[1].trim().removePrefix("*").substringAfterLast('/').lowercase()
            if (targetName.isNotEmpty() && entryName == targetName) {
                return candidateHex
            }
            if (firstBareOrFallback == null && targetName.isEmpty()) {
                firstBareOrFallback = candidateHex
            }
        }
        return firstBareOrFallback
    }

    private fun isValidSha256Hex(value: String): Boolean {
        return value.length == 64 && value.all { it in '0'..'9' || it in 'a'..'f' }
    }
}
