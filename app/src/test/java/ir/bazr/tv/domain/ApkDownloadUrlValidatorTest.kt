package ir.bazr.tv.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApkDownloadUrlValidatorTest {
    @Test
    fun acceptsValidGithubReleaseHttpsUrls() {
        assertTrue(
            ApkDownloadUrlValidator.isAllowedDirectDownloadUrl(
                "https://github.com/yuliskov/SmartTube/releases/download/24.10/smarttube.apk"
            )
        )
        assertTrue(
            ApkDownloadUrlValidator.isAllowedDirectDownloadUrl(
                "https://objects.githubusercontent.com/github-production-release-asset-2e65be/123/file.apk"
            )
        )
        assertTrue(
            ApkDownloadUrlValidator.isAllowedDirectDownloadUrl(
                "https://release-assets.githubusercontent.com/github-production-release-asset/123/file.apk"
            )
        )
    }

    @Test
    fun rejectsHttpUnknownHostsAndTraversal() {
        assertFalse(
            ApkDownloadUrlValidator.isAllowedDirectDownloadUrl(
                "http://github.com/yuliskov/SmartTube/releases/download/24.10/smarttube.apk"
            )
        )
        assertFalse(
            ApkDownloadUrlValidator.isAllowedDirectDownloadUrl(
                "https://evil.example.com/yuliskov/SmartTube/releases/download/24.10/smarttube.apk"
            )
        )
        assertFalse(
            ApkDownloadUrlValidator.isAllowedDirectDownloadUrl(
                "https://github.com/yuliskov/SmartTube/raw/main/smarttube.apk"
            )
        )
        assertFalse(
            ApkDownloadUrlValidator.isAllowedDirectDownloadUrl(
                "https://github.com/yuliskov/SmartTube/releases/download/../evil.apk"
            )
        )
    }

    @Test
    fun allowsHttpsProxyForTrustedOriginalUrl() {
        val original = "https://github.com/BazRIR/bazr/releases/download/v1.0/bazr.apk"
        val proxy = "https://mirror.example.com/"
        val rewritten = ProxyUrlRewriter.rewrite(original, proxy)
        assertTrue(ApkDownloadUrlValidator.isAllowedDownload(original, rewritten, proxy))
        assertFalse(ApkDownloadUrlValidator.isAllowedDownload("https://evil.example.com/app.apk", rewritten, proxy))
        assertFalse(ApkDownloadUrlValidator.isAllowedDownload(original, "http://mirror.example.com/$original", proxy))
    }
}
