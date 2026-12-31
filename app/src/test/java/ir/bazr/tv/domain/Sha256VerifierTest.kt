package ir.bazr.tv.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class Sha256VerifierTest {
    private val hex = "3aacd28eed6cc39bbc301fa2afff998b9e48e526689475487884839d54a66580"
    private val otherHex = "1e63e063911bd7cf26284b90cafbf5b5f3c08eab503fda56500203ae801dd4da"

    @Test
    fun parsesStandardSha256SumFormat() {
        val text = "$hex  bazr-tv-debug-universal.apk\n"
        assertEquals(hex, Sha256Verifier.parseSha256File(text, "bazr-tv-debug-universal.apk"))
    }

    @Test
    fun parsesBinaryMarkerAndMatchesSpecificFile() {
        val text = """
            # generated checksums
            $otherHex *other.apk
            ${hex.uppercase()} *bazr-tv-universal.apk
        """.trimIndent()
        assertEquals(hex, Sha256Verifier.parseSha256File(text, "bazr-tv-universal.apk"))
        assertNull(Sha256Verifier.parseSha256File(text, "missing.apk"))
    }

    @Test
    fun parsesBareDigestAndRejectsInvalidContent() {
        assertEquals(hex, Sha256Verifier.parseSha256File("sha256:$hex", "bazr-tv-universal.apk"))
        assertNull(Sha256Verifier.parseSha256File("not-a-hash", "bazr-tv-universal.apk"))
        assertNull(Sha256Verifier.parseSha256File("", "bazr-tv-universal.apk"))
    }
}
