package ir.bazr.tv.domain

import ir.bazr.tv.data.model.CatalogAnnouncement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AnnouncementPolicyTest {
    private val sample = CatalogAnnouncement(
        id = "bazr-notice-1",
        enabled = true,
        title = "اطلاعیه مهم",
        message = "نسخه جدید بازآر منتشر شد.",
        type = "update",
    )

    @Test
    fun returnsNullWhenAnnouncementIsMissing() {
        assertNull(AnnouncementPolicy.resolveVisibleAnnouncement(null, emptySet()))
    }

    @Test
    fun returnsNullWhenDisabled() {
        assertNull(
            AnnouncementPolicy.resolveVisibleAnnouncement(
                sample.copy(enabled = false),
                emptySet(),
            )
        )
    }

    @Test
    fun returnsNullWhenIdOrContentIsBlank() {
        assertNull(AnnouncementPolicy.resolveVisibleAnnouncement(sample.copy(id = " "), emptySet()))
        assertNull(AnnouncementPolicy.resolveVisibleAnnouncement(sample.copy(title = ""), emptySet()))
        assertNull(AnnouncementPolicy.resolveVisibleAnnouncement(sample.copy(message = "   "), emptySet()))
    }

    @Test
    fun returnsAnnouncementOnceWhenUnseen() {
        val visible = AnnouncementPolicy.resolveVisibleAnnouncement(sample, setOf("older-id"))
        assertEquals(sample, visible)
    }

    @Test
    fun suppressesAnnouncementWhenAlreadySeen() {
        assertNull(AnnouncementPolicy.resolveVisibleAnnouncement(sample, setOf("bazr-notice-1")))
    }

    @Test
    fun showsNewAnnouncementWhenIdChanges() {
        val next = sample.copy(id = "bazr-notice-2")
        val visible = AnnouncementPolicy.resolveVisibleAnnouncement(next, setOf("bazr-notice-1"))
        assertEquals(next, visible)
    }
}
