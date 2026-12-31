package ir.bazr.tv.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import ir.bazr.tv.BuildConfig
import ir.bazr.tv.data.local.CustomRepoStore
import ir.bazr.tv.data.local.SettingsStore
import ir.bazr.tv.data.model.CatalogApp
import ir.bazr.tv.data.model.CatalogDocument
import ir.bazr.tv.data.model.InstalledAppStatus
import ir.bazr.tv.data.model.ReleaseInfo
import ir.bazr.tv.data.remote.BazrApiClient
import ir.bazr.tv.domain.VersionComparator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

data class CatalogLoadResult(
    val document: CatalogDocument,
    val isOfflineFallback: Boolean,
)

class CatalogRepository(
    private val context: Context,
    private val apiClient: BazrApiClient,
    private val settingsStore: SettingsStore,
    private val customRepoStore: CustomRepoStore,
    private val json: Json = BazrApiClient.defaultJson(),
) {
    suspend fun loadCatalog(proxyPrefix: String): CatalogLoadResult {
        runCatching {
            val (doc, raw) = apiClient.fetchCatalog(BuildConfig.CATALOG_URL, proxyPrefix)
            settingsStore.saveCachedCatalogJson(raw)
            return CatalogLoadResult(doc, isOfflineFallback = false)
        }

        val cached = settingsStore.cachedCatalogJson.first()
        if (!cached.isNullOrBlank()) {
            runCatching {
                val doc = json.decodeFromString(CatalogDocument.serializer(), cached)
                return CatalogLoadResult(doc, isOfflineFallback = true)
            }
        }

        val bundled = withContext(Dispatchers.IO) {
            context.assets.open("catalog.json").bufferedReader().use { it.readText() }
        }
        val doc = json.decodeFromString(CatalogDocument.serializer(), bundled)
        return CatalogLoadResult(doc, isOfflineFallback = true)
    }

    suspend fun loadCustomApps(proxyPrefix: String): List<CatalogApp> {
        val repos = customRepoStore.customRepos.first().sorted()
        return repos.map { repo -> apiClient.fetchCustomRepoApp(repo, proxyPrefix) }
    }

    suspend fun checkLatestRelease(repo: String, proxyPrefix: String): ReleaseInfo? {
        return checkLatestReleaseResult(repo, proxyPrefix).getOrNull()
    }

    suspend fun checkLatestReleaseResult(repo: String, proxyPrefix: String): Result<ReleaseInfo?> {
        return runCatching { apiClient.fetchLatestRelease(repo, proxyPrefix) }
    }

    fun getInstalledStatus(app: CatalogApp): InstalledAppStatus {
        val pkg = app.packageName ?: return InstalledAppStatus()
        val installedVersion = readInstalledVersion(pkg) ?: return InstalledAppStatus()
        val hasUpdate = VersionComparator.isUpdateAvailable(
            installedVersion = installedVersion,
            remoteVersion = app.latestRelease?.version
        )
        return InstalledAppStatus(installedVersion = installedVersion, hasUpdate = hasUpdate)
    }

    fun readInstalledVersion(packageName: String): String? {
        return runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, 0)
            }
            info.versionName
        }.getOrNull()
    }

    fun getLaunchIntent(packageName: String) =
        context.packageManager.getLeanbackLaunchIntentForPackage(packageName)
            ?: context.packageManager.getLaunchIntentForPackage(packageName)
}
