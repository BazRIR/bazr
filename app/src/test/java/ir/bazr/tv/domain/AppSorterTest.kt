package ir.bazr.tv.domain

import ir.bazr.tv.data.model.CatalogApp
import org.junit.Assert.assertEquals
import org.junit.Test

class AppSorterTest {
    private fun app(id: String, nameFa: String, stars: Int, featured: Boolean = false) = CatalogApp(
        id = id,
        nameFa = nameFa,
        nameEn = id,
        repo = "BazRIR/$id",
        descriptionFa = "توضیح",
        featured = featured,
        stars = stars,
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
}
