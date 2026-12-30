package ir.bazr.tv.domain

object VersionComparator {
    private val numberRegex = Regex("\\d+")

    fun normalize(raw: String): String {
        return raw.trim().trimStart('v', 'V')
    }

    /**
     * Returns > 0 if [remoteVersion] is newer than [installedVersion],
     * 0 if equal, < 0 if older.
     */
    fun compare(installedVersion: String, remoteVersion: String): Int {
        val left = parseNumericParts(installedVersion)
        val right = parseNumericParts(remoteVersion)
        val maxLen = maxOf(left.size, right.size)
        for (i in 0 until maxLen) {
            val l = left.getOrElse(i) { 0 }
            val r = right.getOrElse(i) { 0 }
            if (l != r) return r.compareTo(l)
        }
        return normalize(remoteVersion).compareTo(normalize(installedVersion), ignoreCase = true)
    }

    fun isUpdateAvailable(installedVersion: String?, remoteVersion: String?): Boolean {
        if (installedVersion.isNullOrBlank() || remoteVersion.isNullOrBlank()) return false
        return compare(installedVersion, remoteVersion) > 0
    }

    private fun parseNumericParts(raw: String): List<Long> {
        val clean = normalize(raw)
        val matches = numberRegex.findAll(clean).mapNotNull { it.value.toLongOrNull() }.toList()
        return matches.ifEmpty { listOf(0L) }
    }
}
