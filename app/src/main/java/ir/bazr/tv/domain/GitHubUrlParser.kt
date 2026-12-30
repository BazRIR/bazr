package ir.bazr.tv.domain

object GitHubUrlParser {
    private val shortRepoRegex = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")
    private val urlRepoRegex = Regex(
        "^(?:https?://)?(?:www\\.)?github\\.com/([A-Za-z0-9_.-]+)/([A-Za-z0-9_.-]+)(?:/.*)?$",
        RegexOption.IGNORE_CASE
    )

    /**
     * Normalizes user input (`owner/repo` or `https://github.com/owner/repo/...`)
     * into canonical `owner/repo` format, or null if invalid.
     */
    fun parseRepo(input: String): String? {
        val trimmed = input.trim().trimEnd('/')
        if (trimmed.isEmpty()) return null

        val match = urlRepoRegex.matchEntire(trimmed)
        if (match != null) {
            val owner = match.groupValues[1]
            val repo = match.groupValues[2].removeSuffix(".git")
            return "$owner/$repo"
        }

        val cleaned = trimmed.removeSuffix(".git")
        return if (shortRepoRegex.matches(cleaned) && !cleaned.contains("..")) {
            cleaned
        } else {
            null
        }
    }
}
