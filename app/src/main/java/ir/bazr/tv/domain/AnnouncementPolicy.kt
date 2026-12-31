package ir.bazr.tv.domain

import ir.bazr.tv.data.model.CatalogAnnouncement

object AnnouncementPolicy {
    fun resolveVisibleAnnouncement(
        announcement: CatalogAnnouncement?,
        seenIds: Set<String>,
    ): CatalogAnnouncement? {
        if (announcement == null) return null
        if (!announcement.enabled) return null
        val id = announcement.id.trim()
        if (id.isEmpty()) return null
        if (announcement.title.isBlank() || announcement.message.isBlank()) return null
        if (id in seenIds) return null
        return announcement
    }
}
