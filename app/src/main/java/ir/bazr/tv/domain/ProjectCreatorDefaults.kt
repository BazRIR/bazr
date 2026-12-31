package ir.bazr.tv.domain

import ir.bazr.tv.data.model.CreatorInfo
import ir.bazr.tv.data.model.ProjectContributor

/**
 * Verified founder/creator metadata sourced from the BazR Git repository history,
 * ensuring the software creator is always introduced inside the app even offline
 * or before external pull requests are merged.
 */
object ProjectCreatorDefaults {
    const val FOUNDER_LOGIN = "m4tinbeigi-official"
    const val FOUNDER_NAME = "Rick Sanchez"
    const val FOUNDER_AVATAR_URL = "https://avatars.githubusercontent.com/u/101627789?v=4"
    const val FOUNDER_HTML_URL = "https://github.com/m4tinbeigi-official"

    fun founderCreatorInfo(contributions: Int = 0): CreatorInfo = CreatorInfo(
        login = FOUNDER_LOGIN,
        name = FOUNDER_NAME,
        avatarUrl = FOUNDER_AVATAR_URL,
        htmlUrl = FOUNDER_HTML_URL,
        isPrimary = true,
        contributions = contributions,
    )

    fun isFounder(login: String): Boolean =
        login.trim().equals(FOUNDER_LOGIN, ignoreCase = true)

    /**
     * Returns the founder's live PR stats when present in [contributors], or a null entry otherwise.
     */
    fun findFounderStats(contributors: List<ProjectContributor>): ProjectContributor? =
        contributors.firstOrNull { isFounder(it.login) }

    /**
     * Returns contributors sorted by PR count excluding the founder spotlight card
     * so the same person is not duplicated directly underneath their spotlight.
     */
    fun otherContributors(contributors: List<ProjectContributor>): List<ProjectContributor> =
        AppSorter.sortProjectContributors(contributors.filterNot { isFounder(it.login) })
}
