package ir.bazr.tv.domain

import ir.bazr.tv.data.model.ProjectContributor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectCreatorDefaultsTest {

    @Test
    fun isFounder_matchesCaseInsensitively() {
        assertTrue(ProjectCreatorDefaults.isFounder("m4tinbeigi-official"))
        assertTrue(ProjectCreatorDefaults.isFounder("  M4TinBeigi-Official "))
        assertFalse(ProjectCreatorDefaults.isFounder("other-dev"))
    }

    @Test
    fun founderCreatorInfo_setsPrimaryAndGitHubUrl() {
        val info = ProjectCreatorDefaults.founderCreatorInfo(contributions = 5)
        assertTrue(info.isPrimary)
        assertEquals("https://github.com/m4tinbeigi-official", info.htmlUrl)
        assertEquals(5, info.contributions)
    }

    @Test
    fun otherContributors_excludesFounderAndSortsByPrCount() {
        val contributors = listOf(
            ProjectContributor(login = "alice", name = "Alice", prCount = 2, mergedPrCount = 1),
            ProjectContributor(login = "m4tinbeigi-official", name = "Rick Sanchez", prCount = 9, mergedPrCount = 9),
            ProjectContributor(login = "bob", name = "Bob", prCount = 4, mergedPrCount = 3),
        )

        val founder = ProjectCreatorDefaults.findFounderStats(contributors)
        assertNotNull(founder)
        assertEquals(9, founder?.prCount)

        val others = ProjectCreatorDefaults.otherContributors(contributors)
        assertEquals(listOf("bob", "alice"), others.map { it.login })
    }

    @Test
    fun findFounderStats_returnsNullWhenMissing() {
        val contributors = listOf(
            ProjectContributor(login = "alice", name = "Alice", prCount = 1),
        )
        assertNull(ProjectCreatorDefaults.findFounderStats(contributors))
    }
}
