package ir.bazr.tv.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProxyUrlRewriterTest {
    @Test
    fun leavesUrlUnchangedWhenProxyBlank() {
        val url = "https://github.com/BazRIR/bazr/releases/download/v1/app.apk"
        assertEquals(url, ProxyUrlRewriter.rewrite(url, ""))
    }

    @Test
    fun prependsNormalizedProxyPrefix() {
        val url = "https://github.com/BazRIR/bazr/releases/download/v1/app.apk"
        assertEquals(
            "https://mirror.example.com/$url",
            ProxyUrlRewriter.rewrite(url, "https://mirror.example.com")
        )
        assertEquals(
            "https://mirror.example.com/$url",
            ProxyUrlRewriter.rewrite(url, "https://mirror.example.com/")
        )
    }

    @Test
    fun validatesHttpsProxyPrefix() {
        assertTrue(ProxyUrlRewriter.isValidProxyPrefix(""))
        assertTrue(ProxyUrlRewriter.isValidProxyPrefix("https://mirror.example.com/"))
        assertFalse(ProxyUrlRewriter.isValidProxyPrefix("http://insecure.example.com/"))
    }
}
