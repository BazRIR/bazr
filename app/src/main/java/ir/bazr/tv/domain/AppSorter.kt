package ir.bazr.tv.domain

import ir.bazr.tv.data.model.CatalogApp
import java.util.Locale

object AppSorter {
    private val byStarsComparator = compareByDescending<CatalogApp> { it.stars }
        .thenByDescending { it.featured }
        .thenBy { it.nameFa }

    /**
     * Sorts apps by GitHub star count (highest first), with deterministic tie-breaking.
     */
    fun sortByStars(apps: List<CatalogApp>): List<CatalogApp> = apps.sortedWith(byStarsComparator)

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
}
