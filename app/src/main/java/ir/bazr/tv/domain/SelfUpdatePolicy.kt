package ir.bazr.tv.domain

import ir.bazr.tv.data.model.ApkAsset
import ir.bazr.tv.data.model.GitHubAssetResponse
import ir.bazr.tv.data.model.ReleaseInfo
import java.net.SocketTimeoutException
import java.net.UnknownHostException

sealed interface SelfUpdateState {
    data object Idle : SelfUpdateState
    data object Checking : SelfUpdateState
    data class UpToDate(val latestTag: String? = null, val checkedAtEpochMs: Long) : SelfUpdateState
    data class UpdateAvailable(val release: ReleaseInfo, val checkedAtEpochMs: Long) : SelfUpdateState
    data class Error(val message: String, val checkedAtEpochMs: Long) : SelfUpdateState
}

object SelfUpdatePolicy {
    const val SELF_UPDATE_APP_ID = "bazr-self-update"

    fun isDebugApplicationId(applicationId: String): Boolean {
        return applicationId.trim().endsWith(".debug", ignoreCase = true)
    }

    /**
     * Picks the best self-update APK matching the installed build variant and device ABIs.
     * Debug installs (`*.debug`) prefer debug-signed assets when present so package IDs match;
     * release installs delegate to [AbiSelector] which skips debug and unsigned assets.
     */
    fun selectAsset(
        assets: List<ApkAsset>,
        supportedAbis: List<String>,
        applicationId: String,
    ): ApkAsset? {
        if (assets.isEmpty()) return null
        if (!isDebugApplicationId(applicationId)) {
            return AbiSelector.selectBestAsset(assets, supportedAbis)
        }

        val debugCandidates = assets.filter { asset ->
            val lower = asset.name.lowercase()
            lower.contains("debug") && !lower.contains("unsigned")
        }
        val pool = debugCandidates.ifEmpty { return AbiSelector.selectBestAsset(assets, supportedAbis) }

        for (abi in supportedAbis) {
            val match = pool.firstOrNull { it.abi.equals(abi, ignoreCase = true) }
            if (match != null) return match
        }
        return pool.firstOrNull { it.abi.equals("universal", ignoreCase = true) } ?: pool.firstOrNull()
    }

    /**
     * Finds a sibling `<apkName>.sha256` checksum asset in the same GitHub release.
     */
    fun findChecksumAsset(
        apkName: String,
        releaseAssets: List<GitHubAssetResponse>,
    ): GitHubAssetResponse? {
        val target = "${apkName.trim()}.sha256"
        return releaseAssets.firstOrNull {
            it.name.equals(target, ignoreCase = true) && it.browserDownloadUrl.isNotBlank()
        }
    }

    fun resolveCheckState(
        currentVersion: String,
        latestRelease: ReleaseInfo?,
        checkedAtEpochMs: Long,
    ): SelfUpdateState {
        if (latestRelease == null) {
            return SelfUpdateState.UpToDate(latestTag = null, checkedAtEpochMs = checkedAtEpochMs)
        }
        val hasUpdate = VersionComparator.isUpdateAvailable(currentVersion, latestRelease.version)
        return if (hasUpdate) {
            SelfUpdateState.UpdateAvailable(release = latestRelease, checkedAtEpochMs = checkedAtEpochMs)
        } else {
            SelfUpdateState.UpToDate(latestTag = latestRelease.tag, checkedAtEpochMs = checkedAtEpochMs)
        }
    }

    fun formatCheckError(error: Throwable): String {
        val msg = error.message.orEmpty()
        return when {
            msg.contains("HTTP 403") || msg.contains("HTTP 429") ->
                "محدودیت موقت درخواست به گیت‌هاب (Rate Limit). چند دقیقه دیگر تلاش کنید یا پروکسی تنظیم نمایید."
            msg.contains("HTTP 404") ->
                "هنوز هیچ ریلیزی در مخزن گیت‌هاب بازآر منتشر نشده است."
            error is SocketTimeoutException ->
                "زمان انتظار اتصال به گیت‌هاب به پایان رسید. اتصال اینترنت یا پروکسی را بررسی کنید."
            error is UnknownHostException ->
                "دسترسی به گیت‌هاب برقرار نشد. اتصال اینترنت یا تنظیمات پروکسی را بررسی کنید."
            else ->
                "خطا در بررسی نسخه جدید از گیت‌هاب: ${msg.ifBlank { "خطای نامشخص شبکه" }}"
        }
    }
}
