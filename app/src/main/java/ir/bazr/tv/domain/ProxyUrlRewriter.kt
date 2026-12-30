package ir.bazr.tv.domain

object ProxyUrlRewriter {
    /**
     * Validates an optional HTTPS proxy prefix URL.
     * Blank input is allowed and means "direct connection".
     */
    fun isValidProxyPrefix(prefix: String): Boolean {
        val trimmed = prefix.trim()
        if (trimmed.isEmpty()) return true
        return trimmed.startsWith("https://", ignoreCase = true) && !trimmed.contains(" ")
    }

    /**
     * Rewrites a target URL through the user-configured proxy prefix if present.
     */
    fun rewrite(targetUrl: String, proxyPrefix: String): String {
        val trimmedProxy = proxyPrefix.trim()
        if (trimmedProxy.isEmpty() || !isValidProxyPrefix(trimmedProxy)) {
            return targetUrl
        }
        val normalizedPrefix = if (trimmedProxy.endsWith("/")) trimmedProxy else "$trimmedProxy/"
        return normalizedPrefix + targetUrl
    }
}
