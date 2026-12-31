package ir.bazr.tv.domain

import java.net.URI

/**
 * Enforces HTTPS-only APK downloads and restricts direct (non-proxied) downloads
 * to trusted GitHub release hosts.
 */
object ApkDownloadUrlValidator {
    private val allowedDirectHosts = setOf(
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
    )

    fun isHttpsUrl(rawUrl: String): Boolean {
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return false
        return uri.scheme?.equals("https", ignoreCase = true) == true && !uri.host.isNullOrBlank()
    }

    fun isAllowedDirectDownloadUrl(rawUrl: String): Boolean {
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return false
        if (uri.scheme?.equals("https", ignoreCase = true) != true) return false
        val host = uri.host?.lowercase() ?: return false
        if (host !in allowedDirectHosts) return false
        val path = uri.path.orEmpty()
        if (path.contains("..")) return false
        if (host == "github.com") {
            return path.lowercase().contains("/releases/")
        }
        return true
    }

    /**
     * Validates a download URL before issuing a network request.
     * When a user explicitly configures a valid HTTPS proxy prefix, any HTTPS
     * target originating from an allowed GitHub release URL is permitted.
     */
    fun isAllowedDownload(originalUrl: String, finalUrl: String, proxyPrefix: String): Boolean {
        if (!isAllowedDirectDownloadUrl(originalUrl)) return false
        if (!isHttpsUrl(finalUrl)) return false
        val hasProxy = proxyPrefix.trim().isNotEmpty() && ProxyUrlRewriter.isValidProxyPrefix(proxyPrefix)
        return if (hasProxy) {
            finalUrl.startsWith(
                proxyPrefix.trim().let { if (it.endsWith("/")) it else "$it/" },
                ignoreCase = true
            )
        } else {
            isAllowedDirectDownloadUrl(finalUrl)
        }
    }
}
