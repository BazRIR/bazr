package ir.bazr.tv.domain

import ir.bazr.tv.data.model.CatalogApp
import ir.bazr.tv.data.model.CreatorInfo
import ir.bazr.tv.data.model.InstalledAppStatus
import ir.bazr.tv.data.model.ProjectContributor
import org.junit.Assert.assertEquals
import org.junit.Test

class AppSorterTest {
    private fun app(
        id: String,
        nameFa: String,
        stars: Int,
        featured: Boolean = false,
        category: String = "media",
        owner: String = "BazRIR",
        contributors: List<CreatorInfo> = emptyList(),
        tags: List<String> = emptyList(),
    ) = CatalogApp(
        id = id,
        nameFa = nameFa,
        nameEn = id,
        repo = "$owner/$id",
        category = category,
        descriptionFa = "توضیح",
        featured = featured,
        stars = stars,
        contributors = contributors,
        tags = tags,
    )

    @Test
    fun sortsDescendingByStarsThenFeaturedThenName() {
        val items = listOf(
            app("low", "آلفا", stars = 50, featured = true),
            app("high", "بتا", stars = 24000, featured = false),
            app("mid-b", "پ", stars = 1200, featured = false),
            app("mid-a", "ب", stars = 1200, featured = true),
        )
        val sorted = AppSorter.sortByStars(items).map { it.id }
        assertEquals(listOf("high", "mid-a", "mid-b", "low"), sorted)
    }

    @Test
    fun formatsStarCounts() {
        assertEquals("0", AppSorter.formatStars(0))
        assertEquals("842", AppSorter.formatStars(842))
        assertEquals("1.5k", AppSorter.formatStars(1500))
        assertEquals("12.3k", AppSorter.formatStars(12340))
    }

    @Test
    fun filtersByCategoryQueryAndSortMode() {
        val items = listOf(
            app("smarttube", "اسمارت‌تیوب", stars = 20000, category = "media", owner = "yuliskov", tags = listOf("youtube")),
            app("vlc", "وی‌ال‌سی", stars = 15000, category = "media", owner = "videolan", tags = listOf("player")),
            app("tv-bro", "تی‌وی برو", stars = 4000, category = "browser_network", owner = "truefedex", tags = listOf("browser")),
        )
        val statuses = mapOf(
            "vlc" to InstalledAppStatus(installedVersion = "3.5.4", hasUpdate = false),
        )

        val mediaInstalledFirst = AppSorter.filterAndSort(
            apps = items,
            categoryId = "media",
            sortMode = AppSortMode.INSTALLED,
            installedStatuses = statuses,
        ).map { it.id }
        assertEquals(listOf("vlc", "smarttube"), mediaInstalledFirst)

        val byCreatorQuery = AppSorter.filterAndSort(
            apps = items,
            query = "yuliskov",
            sortMode = AppSortMode.STARS,
        ).map { it.id }
        assertEquals(listOf("smarttube"), byCreatorQuery)

        val byName = AppSorter.filterAndSort(
            apps = items,
            sortMode = AppSortMode.NAME,
        ).map { it.id }
        assertEquals(listOf("smarttube", "tv-bro", "vlc"), byName)
    }

    @Test
    fun findsAppsByCreatorOrContributor() {
        val contrib = CreatorInfo(login = "alice", name = "Alice")
        val items = listOf(
            app("a", "آ", stars = 10, owner = "alice"),
            app("b", "ب", stars = 50, owner = "other", contributors = listOf(contrib)),
            app("c", "ج", stars = 100, owner = "nobody"),
        )
        val found = AppSorter.appsByCreator(items, "ALICE").map { it.id }
        assertEquals(listOf("b", "a"), found)
    }

    @Test
    fun sortsProjectContributorsByPrCountThenMergedThenLogin() {
        val contributors = listOf(
            ProjectContributor(login = "reza", name = "Reza", prCount = 1, mergedPrCount = 0),
            ProjectContributor(login = "sara", name = "Sara", prCount = 2, mergedPrCount = 1),
            ProjectContributor(login = "ali", name = "Ali", prCount = 5, mergedPrCount = 4),
            ProjectContributor(login = "mina", name = "Mina", prCount = 2, mergedPrCount = 2),
        )
        val sorted = AppSorter.sortProjectContributors(contributors).map { it.login }
        assertEquals(listOf("ali", "mina", "sara", "reza"), sorted)
    }

    @Test
    fun formatsBytesAndIsoDates() {
        assertEquals("0 MB", AppSorter.formatBytes(0))
        assertEquals("512 KB", AppSorter.formatBytes(512 * 1024))
        assertEquals("2.5 MB", AppSorter.formatBytes((2.5 * 1024 * 1024).toLong()))
        assertEquals("2026-12-30", AppSorter.formatIsoDate("2026-12-30T20:35:59Z"))
        assertEquals("custom", AppSorter.formatIsoDate("custom"))
    }
}
