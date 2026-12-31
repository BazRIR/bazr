package ir.bazr.tv.domain

import ir.bazr.tv.data.model.CatalogApp
import ir.bazr.tv.data.model.InstalledAppStatus
import ir.bazr.tv.data.model.ProjectContributor
import java.util.Locale

enum class AppSortMode(val labelFa: String) {
    STARS("بیشترین استار"),
    NAME("نام (الفبایی)"),
    INSTALLED("نصب‌شده‌ها"),
}

object AppSorter {
    private val byStarsComparator = compareByDescending<CatalogApp> { it.stars }
        .thenByDescending { it.featured }
        .thenBy { it.nameFa }

    /**
     * Sorts apps by GitHub star count (highest first), with deterministic tie-breaking.
     */
    fun sortByStars(apps: List<CatalogApp>): List<CatalogApp> = apps.sortedWith(byStarsComparator)

    /**
     * Filters apps by optional search query and category, then sorts using [sortMode].
     */
    fun filterAndSort(
        apps: List<CatalogApp>,
        query: String = "",
        categoryId: String? = null,
        sortMode: AppSortMode = AppSortMode.STARS,
        installedStatuses: Map<String, InstalledAppStatus> = emptyMap(),
    ): List<CatalogApp> {
        val q = query.trim().lowercase(Locale.ROOT)
        val filtered = apps.filter { app ->
            val matchesCategory = categoryId.isNullOrBlank() || app.category == categoryId
            val matchesQuery = q.isEmpty() ||
                app.nameFa.lowercase(Locale.ROOT).contains(q) ||
                app.nameEn.lowercase(Locale.ROOT).contains(q) ||
                app.repo.lowercase(Locale.ROOT).contains(q) ||
                app.descriptionFa.lowercase(Locale.ROOT).contains(q) ||
                app.primaryCreator.displayName.lowercase(Locale.ROOT).contains(q) ||
                app.tags.any { it.lowercase(Locale.ROOT).contains(q) }
            matchesCategory && matchesQuery
        }

        return when (sortMode) {
            AppSortMode.STARS -> filtered.sortedWith(byStarsComparator)
            AppSortMode.NAME -> filtered.sortedBy { it.nameFa }
            AppSortMode.INSTALLED -> filtered.sortedWith(
                compareByDescending<CatalogApp> { installedStatuses[it.id]?.isInstalled == true }
                    .thenByDescending { it.stars }
                    .thenBy { it.nameFa }
            )
        }
    }

    /**
     * Sorts project contributors descending by total PR count, then merged PR count, then login.
     */
    fun sortProjectContributors(contributors: List<ProjectContributor>): List<ProjectContributor> {
        return contributors.sortedWith(
            compareByDescending<ProjectContributor> { it.prCount }
                .thenByDescending { it.mergedPrCount }
                .thenBy { it.login.lowercase(Locale.ROOT) }
        )
    }

    /**
     * Returns all apps where [creatorLogin] is the primary creator or a contributor.
     */
    fun appsByCreator(apps: List<CatalogApp>, creatorLogin: String): List<CatalogApp> {
        val target = creatorLogin.trim()
        if (target.isEmpty()) return emptyList()
        return sortByStars(
            apps.filter { app ->
                app.primaryCreator.login.equals(target, ignoreCase = true) ||
                    app.contributors.any { it.login.equals(target, ignoreCase = true) }
            }
        )
    }

    /**
     * Formats star count concisely for TV cards (e.g., 12500 -> "12.5k").
     */
    fun formatStars(stars: Int): String {
        return when {
            stars >= 1_000_000 -> String.format(Locale.US, "%.1fM", stars / 1_000_000.0)
            stars >= 1_000 -> String.format(Locale.US, "%.1fk", stars / 1_000.0)
            else -> stars.toString()
        }
    }

    /**
     * Formats byte size into a compact human-readable label.
     */
    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 MB"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
            else -> "$bytes B"
        }
    }

    /**
     * Extracts a clean YYYY-MM-DD date from an ISO timestamp string.
     */
    fun formatIsoDate(iso: String): String {
        val trimmed = iso.trim()
        return if (trimmed.length >= 10 && trimmed[4] == '-' && trimmed[7] == '-') {
            trimmed.substring(0, 10)
        } else {
            trimmed
        }
    }
}
