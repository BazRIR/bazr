package ir.bazr.tv.viewmodel

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ir.bazr.tv.BuildConfig
import ir.bazr.tv.data.CatalogRepository
import ir.bazr.tv.data.local.CustomRepoStore
import ir.bazr.tv.data.local.SettingsStore
import ir.bazr.tv.data.model.ApkAsset
import ir.bazr.tv.data.model.CatalogApp
import ir.bazr.tv.data.model.CategoryEntry
import ir.bazr.tv.data.model.InstalledAppStatus
import ir.bazr.tv.data.model.ReleaseInfo
import ir.bazr.tv.data.remote.BazrApiClient
import ir.bazr.tv.domain.AbiSelector
import ir.bazr.tv.domain.GitHubUrlParser
import ir.bazr.tv.domain.ProxyUrlRewriter
import ir.bazr.tv.domain.VersionComparator
import ir.bazr.tv.install.ApkDownloader
import ir.bazr.tv.install.ApkInstaller
import ir.bazr.tv.install.DownloadState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BazrUiState(
    val isLoading: Boolean = true,
    val isOfflineFallback: Boolean = false,
    val categories: List<CategoryEntry> = emptyList(),
    val apps: List<CatalogApp> = emptyList(),
    val customApps: List<CatalogApp> = emptyList(),
    val installedStatuses: Map<String, InstalledAppStatus> = emptyMap(),
    val selfUpdateRelease: ReleaseInfo? = null,
    val searchQuery: String = "",
    val proxyPrefix: String = "",
    val addRepoInput: String = "",
    val addRepoMessage: String? = null,
    val settingsMessage: String? = null,
    val downloadState: DownloadState = DownloadState.Idle,
    val selectedApp: CatalogApp? = null,
    val supportedAbis: List<String> = Build.SUPPORTED_ABIS.toList(),
) {
    val allApps: List<CatalogApp> get() = apps + customApps

    val updatesList: List<CatalogApp>
        get() = allApps.filter { app -> installedStatuses[app.id]?.hasUpdate == true }

    val updateBadgeCount: Int
        get() = updatesList.size + (if (selfUpdateRelease != null) 1 else 0)
}

class BazrViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsStore = SettingsStore(application)
    private val customRepoStore = CustomRepoStore(application)
    private val apiClient = BazrApiClient()
    private val repository = CatalogRepository(application, apiClient, settingsStore, customRepoStore)
    private val downloader = ApkDownloader(application)
    private val installer = ApkInstaller(application)

    private val _uiState = MutableStateFlow(BazrUiState())
    val uiState: StateFlow<BazrUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val savedProxy = settingsStore.proxyPrefix.first()
            _uiState.update { it.copy(proxyPrefix = savedProxy) }
            refreshAll()
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val proxy = _uiState.value.proxyPrefix
            val catalogResult = repository.loadCatalog(proxy)
            val customApps = runCatching { repository.loadCustomApps(proxy) }.getOrDefault(emptyList())
            val allApps = catalogResult.document.apps + customApps
            val installedMap = allApps.associate { app -> app.id to repository.getInstalledStatus(app) }

            val selfRel = repository.checkLatestRelease(BuildConfig.SELF_REPO, proxy)
            val hasSelfUpdate = VersionComparator.isUpdateAvailable(
                BuildConfig.VERSION_NAME,
                selfRel?.version
            )

            _uiState.update {
                it.copy(
                    isLoading = false,
                    isOfflineFallback = catalogResult.isOfflineFallback,
                    categories = catalogResult.document.categories,
                    apps = catalogResult.document.apps,
                    customApps = customApps,
                    installedStatuses = installedMap,
                    selfUpdateRelease = if (hasSelfUpdate) selfRel else null,
                )
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectApp(app: CatalogApp?) {
        _uiState.update { it.copy(selectedApp = app) }
    }

    fun updateAddRepoInput(value: String) {
        _uiState.update { it.copy(addRepoInput = value, addRepoMessage = null) }
    }

    fun addCustomRepo() {
        val raw = _uiState.value.addRepoInput
        val normalized = GitHubUrlParser.parseRepo(raw)
        if (normalized == null) {
            _uiState.update {
                it.copy(addRepoMessage = "فرمت نامعتبر است. مثل yuliskov/SmartTube یا لینک کامل گیت‌هاب وارد کنید.")
            }
            return
        }
        viewModelScope.launch {
            customRepoStore.addRepo(normalized)
            _uiState.update {
                it.copy(addRepoInput = "", addRepoMessage = "مخزن $normalized اضافه شد.")
            }
            refreshAll()
        }
    }

    fun removeCustomRepo(repo: String) {
        viewModelScope.launch {
            customRepoStore.removeRepo(repo)
            refreshAll()
        }
    }

    fun saveProxyPrefix(rawPrefix: String) {
        val trimmed = rawPrefix.trim()
        if (!ProxyUrlRewriter.isValidProxyPrefix(trimmed)) {
            _uiState.update {
                it.copy(settingsMessage = "آدرس پروکسی باید با https:// شروع شود یا خالی باشد.")
            }
            return
        }
        viewModelScope.launch {
            settingsStore.setProxyPrefix(trimmed)
            _uiState.update {
                it.copy(proxyPrefix = trimmed, settingsMessage = "تنظیمات ذخیره شد.")
            }
        }
    }

    fun bestAssetFor(app: CatalogApp): ApkAsset? {
        return AbiSelector.selectBestAsset(
            assets = app.latestRelease?.assets.orEmpty(),
            supportedAbis = _uiState.value.supportedAbis,
        )
    }

    fun downloadAndInstall(app: CatalogApp, chosenAsset: ApkAsset? = null) {
        val asset = chosenAsset ?: bestAssetFor(app)
        if (asset == null) {
            _uiState.update {
                it.copy(downloadState = DownloadState.Error(app.id, "فایل APK در آخرین ریلیز پیدا نشد."))
            }
            return
        }
        startDownload(app.id, asset)
    }

    fun downloadSelfUpdate() {
        val release = _uiState.value.selfUpdateRelease ?: return
        val asset = AbiSelector.selectBestAsset(release.assets, _uiState.value.supportedAbis) ?: return
        startDownload("bazr-self-update", asset)
    }

    private fun startDownload(appId: String, asset: ApkAsset) {
        viewModelScope.launch {
            try {
                _uiState.update { it.copy(downloadState = DownloadState.Downloading(appId, 0f, 0L, asset.sizeBytes)) }
                val file = downloader.downloadAndVerify(
                    appId = appId,
                    asset = asset,
                    proxyPrefix = _uiState.value.proxyPrefix,
                ) { state ->
                    _uiState.update { it.copy(downloadState = state) }
                }
                _uiState.update { it.copy(downloadState = DownloadState.ReadyToInstall(appId, file)) }
                installer.installApk(file)
            } catch (exc: Exception) {
                _uiState.update {
                    it.copy(
                        downloadState = DownloadState.Error(
                            appId,
                            exc.message ?: "خطا در دانلود یا نصب فایل."
                        )
                    )
                }
            }
        }
    }

    fun openInstalledApp(app: CatalogApp) {
        val pkg = app.packageName ?: return
        val intent = repository.getLaunchIntent(pkg) ?: return
        getApplication<Application>().startActivity(intent)
    }

    fun clearDownloadError() {
        _uiState.update { it.copy(downloadState = DownloadState.Idle) }
    }
}
