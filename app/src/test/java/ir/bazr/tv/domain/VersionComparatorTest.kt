package ir.bazr.tv.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionComparatorTest {
    @Test
    fun detectsNewerSemver() {
        assertTrue(VersionComparator.isUpdateAvailable("1.2.0", "v1.3.0"))
        assertTrue(VersionComparator.isUpdateAvailable("24.9", "24.10"))
    }

    @Test
    fun rejectsSameOrOlderVersion() {
        assertFalse(VersionComparator.isUpdateAvailable("1.3.0", "v1.3.0"))
        assertFalse(VersionComparator.isUpdateAvailable("2.0.0", "1.9.9"))
    }

    @Test
    fun handlesMissingVersions() {
        assertFalse(VersionComparator.isUpdateAvailable(null, "1.0.0"))
        assertFalse(VersionComparator.isUpdateAvailable("1.0.0", null))
    }

    @Test
    fun ordersAutomatedBuildTagsMonotonically() {
        assertTrue(VersionComparator.isUpdateAvailable("0.1.0", "v0.1.0-build.2"))
        assertTrue(VersionComparator.isUpdateAvailable("0.1.0-build.2", "v0.1.0-build.3"))
        assertTrue(VersionComparator.isUpdateAvailable("0.1.0-build.3", "v0.1.1"))
        assertFalse(VersionComparator.isUpdateAvailable("0.1.0-build.2", "v0.1.0-build.2"))
        assertFalse(VersionComparator.isUpdateAvailable("0.1.0-build.2", "v0.1.0"))
    }
}
