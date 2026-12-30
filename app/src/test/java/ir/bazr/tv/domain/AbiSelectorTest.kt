package ir.bazr.tv.domain

import ir.bazr.tv.data.model.ApkAsset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AbiSelectorTest {
    @Test
    fun selectsExactSupportedAbiBeforeUniversal() {
        val assets = listOf(
            ApkAsset("app-universal.apk", "https://example.com/u.apk", 10, "universal"),
            ApkAsset("app-armeabi-v7a.apk", "https://example.com/v7.apk", 10, "armeabi-v7a"),
            ApkAsset("app-arm64-v8a.apk", "https://example.com/v8.apk", 10, "arm64-v8a"),
        )
        val picked = AbiSelector.selectBestAsset(assets, listOf("arm64-v8a", "armeabi-v7a"))
        assertEquals("app-arm64-v8a.apk", picked?.name)
    }

    @Test
    fun fallsBackToUniversalWhenNoAbiMatch() {
        val assets = listOf(
            ApkAsset("app-x86_64.apk", "https://example.com/x64.apk", 10, "x86_64"),
            ApkAsset("app-universal.apk", "https://example.com/u.apk", 10, "universal"),
        )
        val picked = AbiSelector.selectBestAsset(assets, listOf("arm64-v8a"))
        assertEquals("app-universal.apk", picked?.name)
    }

    @Test
    fun skipsDebugApkWhenReleaseExists() {
        val assets = listOf(
            ApkAsset("app-arm64-v8a-debug.apk", "https://example.com/dbg.apk", 10, "arm64-v8a"),
            ApkAsset("app-arm64-v8a-release.apk", "https://example.com/rel.apk", 10, "arm64-v8a"),
        )
        val picked = AbiSelector.selectBestAsset(assets, listOf("arm64-v8a"))
        assertEquals("app-arm64-v8a-release.apk", picked?.name)
    }

    @Test
    fun returnsNullForEmptyList() {
        assertNull(AbiSelector.selectBestAsset(emptyList(), listOf("arm64-v8a")))
    }
}
