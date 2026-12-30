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
        return if (hex.length == 64 && hex.all { it in '0'..'9' || it in 'a'..'f' }) hex else null
    }
}
