package ir.bazr.tv.domain

import ir.bazr.tv.data.model.ApkAsset
import ir.bazr.tv.data.model.GitHubAssetResponse
import ir.bazr.tv.data.model.ReleaseInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException

class SelfUpdatePolicyTest {
    private val releaseAsset = ApkAsset(
        name = "bazr-tv-universal.apk",
        downloadUrl = "https://github.com/BazRIR/bazr/releases/download/v0.2.0/bazr-tv-universal.apk",
        abi = "universal",
    )
    private val debugAsset = ApkAsset(
        name = "bazr-tv-debug-universal.apk",
        downloadUrl = "https://github.com/BazRIR/bazr/releases/download/v0.2.0/bazr-tv-debug-universal.apk",
        abi = "universal",
    )

    @Test
    fun selectsMatchingVariantAsset() {
        assertEquals(
            releaseAsset,
            SelfUpdatePolicy.selectAsset(listOf(debugAsset, releaseAsset), listOf("arm64-v8a"), "ir.bazr.tv"),
        )
        assertEquals(
            debugAsset,
            SelfUpdatePolicy.selectAsset(listOf(releaseAsset, debugAsset), listOf("arm64-v8a"), "ir.bazr.tv.debug"),
        )
    }

    @Test
    fun fallsBackWhenOnlySingleVariantExists() {
        assertEquals(
            debugAsset,
            SelfUpdatePolicy.selectAsset(listOf(debugAsset), listOf("arm64-v8a"), "ir.bazr.tv"),
        )
        assertEquals(
            releaseAsset,
            SelfUpdatePolicy.selectAsset(listOf(releaseAsset), listOf("arm64-v8a"), "ir.bazr.tv.debug"),
        )
        assertNull(SelfUpdatePolicy.selectAsset(emptyList(), listOf("arm64-v8a"), "ir.bazr.tv"))
    }

    @Test
    fun findsSiblingSha256AssetCaseInsensitive() {
        val assets = listOf(
            GitHubAssetResponse(name = "bazr-tv-universal.apk", browserDownloadUrl = "https://github.com/BazRIR/bazr/releases/download/v0.1.0/bazr-tv-universal.apk"),
            GitHubAssetResponse(name = "bazr-tv-universal.apk.SHA256", browserDownloadUrl = "https://github.com/BazRIR/bazr/releases/download/v0.1.0/bazr-tv-universal.apk.SHA256"),
        )
        val match = SelfUpdatePolicy.findChecksumAsset("bazr-tv-universal.apk", assets)
        assertNotNull(match)
        assertEquals("bazr-tv-universal.apk.SHA256", match?.name)
    }

    @Test
    fun resolvesUpdateAvailableAndUpToDateStates() {
        val release = ReleaseInfo(tag = "v0.1.0-build.2", version = "0.1.0-build.2", assets = listOf(debugAsset))
        val available = SelfUpdatePolicy.resolveCheckState("0.1.0", release, 100L)
        assertTrue(available is SelfUpdateState.UpdateAvailable)

        val upToDate = SelfUpdatePolicy.resolveCheckState("0.1.0-build.2", release, 200L)
        assertTrue(upToDate is SelfUpdateState.UpToDate)
        assertEquals("v0.1.0-build.2", (upToDate as SelfUpdateState.UpToDate).latestTag)

        val empty = SelfUpdatePolicy.resolveCheckState("0.1.0", null, 300L)
        assertTrue(empty is SelfUpdateState.UpToDate)
        assertNull((empty as SelfUpdateState.UpToDate).latestTag)
    }

    @Test
    fun mapsKnownGitHubErrorsToPersianMessages() {
        assertTrue(SelfUpdatePolicy.formatCheckError(IOException("HTTP 403 for https://api.github.com")).contains("Rate Limit"))
        assertTrue(SelfUpdatePolicy.formatCheckError(IOException("HTTP 404 for https://api.github.com")).contains("ریلیزی"))
        assertTrue(SelfUpdatePolicy.formatCheckError(SocketTimeoutException("timeout")).contains("زمان انتظار"))
        assertFalse(SelfUpdatePolicy.formatCheckError(IOException("boom")).isBlank())
    }
}
