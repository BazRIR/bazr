package ir.bazr.tv.viewmodel

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ir.bazr.tv.BuildConfig
import ir.bazr.tv.data.CatalogRepository
import ir.bazr.tv.data.local.CustomRepoStore
import ir.bazr.tv.data.local.OtpSessionStore
import ir.bazr.tv.data.local.SettingsStore
import ir.bazr.tv.data.model.ApkAsset
import ir.bazr.tv.data.model.CatalogAnnouncement
import ir.bazr.tv.data.model.CatalogApp
import ir.bazr.tv.data.model.CategoryEntry
import ir.bazr.tv.data.model.InstalledAppStatus
import ir.bazr.tv.data.model.OtpSession
import ir.bazr.tv.data.model.OtpStep
import ir.bazr.tv.data.model.OtpUiState
import ir.bazr.tv.data.model.ProjectContributor
import ir.bazr.tv.data.model.ReleaseInfo
import ir.bazr.tv.data.remote.BazrApiClient
import ir.bazr.tv.data.remote.OtpApiClient
import ir.bazr.tv.data.remote.OtpApiException
import ir.bazr.tv.domain.AbiSelector
import ir.bazr.tv.domain.AnnouncementPolicy
import ir.bazr.tv.domain.AppSorter
import ir.bazr.tv.domain.GitHubUrlParser
import ir.bazr.tv.domain.PhoneNumberValidator
import ir.bazr.tv.domain.ProxyUrlRewriter
import ir.bazr.tv.domain.SelfUpdatePolicy
import ir.bazr.tv.domain.SelfUpdateState
import ir.bazr.tv.domain.VersionComparator
import ir.bazr.tv.install.ApkDownloader
import ir.bazr.tv.install.ApkInstaller
import ir.bazr.tv.install.DownloadState
import ir.bazr.tv.install.InstallLaunchResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BazrUiState(
    val isLoading: Boolean = true,
    val isOfflineFallback: Boolean = false,
    val catalogGeneratedAt: String = "",
    val categories: List<CategoryEntry> = emptyList(),
    val projectContributors: List<ProjectContributor> = emptyList(),
    val apps: List<CatalogApp> = emptyList(),
    val customApps: List<CatalogApp> = emptyList(),
    val installedStatuses: Map<String, InstalledAppStatus> = emptyMap(),
    val selfUpdateState: SelfUpdateState = SelfUpdateState.Idle,
    val searchQuery: String = "",
    val recentSearches: List<String> = emptyList(),
    val proxyPrefix: String = "",
    val isTestingProxy: Boolean = false,
    val proxyTestMessage: String? = null,
    val proxyTestIsError: Boolean = false,
    val addRepoInput: String = "",
    val isAddingRepo: Boolean = false,
    val addRepoMessage: String? = null,
    val addRepoIsError: Boolean = false,
    val settingsMessage: String? = null,
    val cacheSizeBytes: Long = 0L,
    val onboardingCompleted: Boolean = true,
    val activeAnnouncement: CatalogAnnouncement? = null,
    val seenAnnouncementIds: Set<String> = emptySet(),
    val canInstallUnknownApps: Boolean = true,
    val downloadState: DownloadState = DownloadState.Idle,
    val installNotice: String? = null,
    val selectedApp: CatalogApp? = null,
    val supportedAbis: List<String> = Build.SUPPORTED_ABIS.toList(),
    val otpSession: OtpSession = OtpSession(),
    val otpUiState: OtpUiState = OtpUiState(),
) {
    val allApps: List<CatalogApp> get() = apps + customApps

    val selfUpdateRelease: ReleaseInfo?
        get() = (selfUpdateState as? SelfUpdateState.UpdateAvailable)?.release

    val updatesList: List<CatalogApp>
        get() = AppSorter.sortByStars(allApps.filter { app -> installedStatuses[app.id]?.hasUpdate == true })

    val installedAppsList: List<CatalogApp>
        get() = AppSorter.sortByStars(allApps.filter { app -> installedStatuses[app.id]?.isInstalled == true })

    val updateBadgeCount: Int
        get() = updatesList.size + (if (selfUpdateRelease != null) 1 else 0)
}

class BazrViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsStore = SettingsStore(application)
    private val customRepoStore = CustomRepoStore(application)
    private val otpSessionStore = OtpSessionStore(application)
    private val apiClient = BazrApiClient()
    private val otpApiClient = OtpApiClient()
    private val repository = CatalogRepository(application, apiClient, settingsStore, customRepoStore)
    private val downloader = ApkDownloader(application)
    private val installer = ApkInstaller(application)

    private val _uiState = MutableStateFlow(BazrUiState())
    val uiState: StateFlow<BazrUiState> = _uiState.asStateFlow()

    private var activeDownloadJob: Job? = null
    private var otpCountdownJob: Job? = null
    private var pendingInstallAppId: String? = null

    init {
        viewModelScope.launch {
            val savedProxy = settingsStore.proxyPrefix.first()
            val onboardingDone = settingsStore.onboardingCompleted.first()
            val recents = settingsStore.recentSearches.first()
            val seenAnnouncements = settingsStore.seenAnnouncementIds.first()
            val savedOtpSession = otpSessionStore.session.first()
            _uiState.update {
                it.copy(
                    proxyPrefix = savedProxy,
                    onboardingCompleted = onboardingDone,
                    recentSearches = recents,
                    seenAnnouncementIds = seenAnnouncements,
                    otpSession = savedOtpSession,
                    canInstallUnknownApps = installer.canInstallUnknownApps(),
                    cacheSizeBytes = downloader.getCacheSizeBytes(),
                )
            }
            refreshAll()
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, selfUpdateState = SelfUpdateState.Checking) }
            val proxy = _uiState.value.proxyPrefix
            val catalogResult = repository.loadCatalog(proxy)
            val customApps = runCatching { repository.loadCustomApps(proxy) }.getOrDefault(emptyList())
            val allApps = catalogResult.document.apps + customApps
            val installedMap = allApps.associate { app -> app.id to repository.getInstalledStatus(app) }
            val nextSelfUpdateState = fetchSelfUpdateState(proxy)
            val contributors = if (catalogResult.document.projectContributors.isNotEmpty()) {
                AppSorter.sortProjectContributors(catalogResult.document.projectContributors)
            } else if (!catalogResult.isOfflineFallback) {
                runCatching {
                    apiClient.fetchProjectContributors(BuildConfig.SELF_REPO, proxy)
                }.getOrDefault(emptyList())
            } else {
                emptyList()
            }

            _uiState.update { state ->
                val visibleAnnouncement = AnnouncementPolicy.resolveVisibleAnnouncement(
                    announcement = catalogResult.document.announcement,
                    seenIds = state.seenAnnouncementIds,
                )
                state.copy(
                    isLoading = false,
                    isOfflineFallback = catalogResult.isOfflineFallback,
                    catalogGeneratedAt = catalogResult.document.generatedAt,
                    categories = catalogResult.document.categories,
                    projectContributors = contributors,
                    apps = catalogResult.document.apps,
                    customApps = customApps,
                    installedStatuses = installedMap,
                    selfUpdateState = nextSelfUpdateState,
                    activeAnnouncement = visibleAnnouncement,
                    canInstallUnknownApps = installer.canInstallUnknownApps(),
                    cacheSizeBytes = downloader.getCacheSizeBytes(),
                )
            }
        }
    }

    fun checkSelfUpdate() {
        if (_uiState.value.selfUpdateState is SelfUpdateState.Checking) return
        viewModelScope.launch {
            _uiState.update { it.copy(selfUpdateState = SelfUpdateState.Checking) }
            val nextState = fetchSelfUpdateState(_uiState.value.proxyPrefix)
            _uiState.update {
                it.copy(
                    selfUpdateState = nextState,
                    canInstallUnknownApps = installer.canInstallUnknownApps(),
                )
            }
        }
    }

    private suspend fun fetchSelfUpdateState(proxy: String): SelfUpdateState {
        val checkedAt = System.currentTimeMillis()
        val result = repository.checkLatestReleaseResult(BuildConfig.SELF_REPO, proxy)
        return result.fold(
            onSuccess = { release ->
                SelfUpdatePolicy.resolveCheckState(
                    currentVersion = BuildConfig.VERSION_NAME,
                    latestRelease = release,
                    checkedAtEpochMs = checkedAt,
                )
            },
            onFailure = { err ->
                SelfUpdateState.Error(
                    message = SelfUpdatePolicy.formatCheckError(err),
                    checkedAtEpochMs = checkedAt,
                )
            },
        )
    }

    fun refreshPermissionState() {
        val canInstall = installer.canInstallUnknownApps()
        val currentDownload = _uiState.value.downloadState
        val pendingId = pendingInstallAppId
        _uiState.update {
            it.copy(
                canInstallUnknownApps = canInstall,
                cacheSizeBytes = downloader.getCacheSizeBytes(),
            )
        }
        if (canInstall && pendingId != null && currentDownload is DownloadState.ReadyToInstall && currentDownload.appId == pendingId) {
            pendingInstallAppId = null
            handleInstallLaunch(currentDownload.appId, currentDownload.file)
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            settingsStore.setOnboardingCompleted(true)
            _uiState.update { it.copy(onboardingCompleted = true) }
        }
    }

    fun dismissAnnouncement(announcementId: String) {
        val cleaned = announcementId.trim()
        if (cleaned.isEmpty()) {
            _uiState.update { it.copy(activeAnnouncement = null) }
            return
        }
        viewModelScope.launch {
            settingsStore.markAnnouncementSeen(cleaned)
            _uiState.update { state ->
                state.copy(
                    seenAnnouncementIds = state.seenAnnouncementIds + cleaned,
                    activeAnnouncement = null,
                )
            }
        }
    }

    fun openUnknownSourcesSettings() {
        installer.openUnknownSourcesSettings()
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun commitRecentSearch(query: String) {
        viewModelScope.launch {
            settingsStore.addRecentSearch(query)
            _uiState.update { it.copy(recentSearches = settingsStore.recentSearches.first()) }
        }
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            settingsStore.clearRecentSearches()
            _uiState.update { it.copy(recentSearches = emptyList()) }
        }
    }

    fun selectApp(app: CatalogApp?) {
        _uiState.update { it.copy(selectedApp = app) }
    }

    fun updateAddRepoInput(value: String) {
        _uiState.update { it.copy(addRepoInput = value, addRepoMessage = null, addRepoIsError = false) }
    }

    fun addCustomRepo() {
        val raw = _uiState.value.addRepoInput
        val normalized = GitHubUrlParser.parseRepo(raw)
        if (normalized == null) {
            _uiState.update {
                it.copy(
                    addRepoMessage = "فرمت نامعتبر است. مثل yuliskov/SmartTube یا لینک کامل گیت‌هاب وارد کنید.",
                    addRepoIsError = true,
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAddingRepo = true, addRepoMessage = null, addRepoIsError = false) }
            try {
                customRepoStore.addRepo(normalized)
                _uiState.update {
                    it.copy(
                        addRepoInput = "",
                        isAddingRepo = false,
                        addRepoMessage = "مخزن $normalized با موفقیت اضافه شد.",
                        addRepoIsError = false,
                    )
                }
                refreshAll()
            } catch (exc: Exception) {
                _uiState.update {
                    it.copy(
                        isAddingRepo = false,
                        addRepoMessage = exc.message ?: "خطا در افزودن مخزن.",
                        addRepoIsError = true,
                    )
                }
            }
        }
    }

    fun removeCustomRepo(repo: String) {
        viewModelScope.launch {
            customRepoStore.removeRepo(repo)
            _uiState.update {
                it.copy(addRepoMessage = "مخزن $repo حذف شد.", addRepoIsError = false)
            }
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

    fun testProxyConnection(rawPrefix: String) {
        val trimmed = rawPrefix.trim()
        if (!ProxyUrlRewriter.isValidProxyPrefix(trimmed)) {
            _uiState.update {
                it.copy(
                    proxyTestMessage = "فرمت آدرس نامعتبر است؛ باید با https:// شروع شود.",
                    proxyTestIsError = true,
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(isTestingProxy = true, proxyTestMessage = null, proxyTestIsError = false)
            }
            val result = apiClient.testConnection(BuildConfig.CATALOG_URL, trimmed)
            result.onSuccess { latencyMs ->
                _uiState.update {
                    it.copy(
                        isTestingProxy = false,
                        proxyTestMessage = "اتصال برقرار است (${latencyMs}ms).",
                        proxyTestIsError = false,
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isTestingProxy = false,
                        proxyTestMessage = err.message ?: "خطا در برقراری ارتباط.",
                        proxyTestIsError = true,
                    )
                }
            }
        }
    }

    fun clearApkCache() {
        viewModelScope.launch {
            val freed = downloader.clearApkCache()
            _uiState.update {
                it.copy(
                    cacheSizeBytes = downloader.getCacheSizeBytes(),
                    settingsMessage = "کش APK پاک شد (${AppSorter.formatBytes(freed)} آزاد شد).",
                )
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
        startDownload(app.id, asset, expectedPackageName = app.packageName)
    }

    fun selfUpdateAssetFor(release: ReleaseInfo): ApkAsset? {
        return SelfUpdatePolicy.selectAsset(
            assets = release.assets,
            supportedAbis = _uiState.value.supportedAbis,
            applicationId = BuildConfig.APPLICATION_ID,
        )
    }

    fun downloadSelfUpdate() {
        val release = _uiState.value.selfUpdateRelease
        if (release == null) {
            _uiState.update {
                it.copy(
                    downloadState = DownloadState.Error(
                        SelfUpdatePolicy.SELF_UPDATE_APP_ID,
                        "اطلاعات نسخه جدید بازآر در دسترس نیست. دوباره از گیت‌هاب بررسی کنید."
                    ),
                    installNotice = null,
                )
            }
            return
        }
        val asset = selfUpdateAssetFor(release)
        if (asset == null) {
            _uiState.update {
                it.copy(
                    downloadState = DownloadState.Error(
                        SelfUpdatePolicy.SELF_UPDATE_APP_ID,
                        "در آخرین ریلیز گیت‌هاب بازآر (${release.tag}) فایل APK پیدا نشد."
                    ),
                    installNotice = null,
                )
            }
            return
        }
        startDownload(SelfUpdatePolicy.SELF_UPDATE_APP_ID, asset, expectedPackageName = BuildConfig.APPLICATION_ID)
    }

    fun installReadyDownload(appId: String) {
        val current = _uiState.value.downloadState
        if (current is DownloadState.ReadyToInstall && current.appId == appId) {
            handleInstallLaunch(appId, current.file)
        }
    }

    fun cancelDownload() {
        activeDownloadJob?.cancel()
        activeDownloadJob = null
        pendingInstallAppId = null
        _uiState.update { it.copy(downloadState = DownloadState.Idle, installNotice = null) }
    }

    private fun startDownload(appId: String, asset: ApkAsset, expectedPackageName: String? = null) {
        activeDownloadJob?.cancel()
        pendingInstallAppId = null
        activeDownloadJob = viewModelScope.launch {
            try {
                _uiState.update {
                    it.copy(
                        downloadState = DownloadState.Downloading(appId, 0f, 0L, asset.sizeBytes),
                        installNotice = null,
                    )
                }
                val file = downloader.downloadAndVerify(
                    appId = appId,
                    asset = asset,
                    proxyPrefix = _uiState.value.proxyPrefix,
                    expectedPackageName = expectedPackageName,
                ) { state ->
                    _uiState.update { it.copy(downloadState = state) }
                }
                _uiState.update {
                    it.copy(
                        downloadState = DownloadState.ReadyToInstall(appId, file),
                        cacheSizeBytes = downloader.getCacheSizeBytes(),
                    )
                }
                handleInstallLaunch(appId, file)
            } catch (_: CancellationException) {
                pendingInstallAppId = null
                _uiState.update { it.copy(downloadState = DownloadState.Idle, installNotice = null) }
            } catch (exc: Exception) {
                pendingInstallAppId = null
                _uiState.update {
                    it.copy(
                        downloadState = DownloadState.Error(
                            appId,
                            exc.message ?: "خطا در دانلود یا نصب فایل."
                        ),
                        installNotice = null,
                    )
                }
            }
        }
    }

    private fun handleInstallLaunch(appId: String, file: java.io.File) {
        when (val result = installer.launchApkInstall(file)) {
            InstallLaunchResult.Launched -> {
                pendingInstallAppId = null
                _uiState.update { it.copy(installNotice = null) }
            }
            InstallLaunchResult.PermissionRequired -> {
                pendingInstallAppId = appId
                _uiState.update {
                    it.copy(
                        canInstallUnknownApps = false,
                        installNotice = "مجوز «نصب از منابع ناشناخته» غیرفعال است. پس از فعال‌سازی و بازگشت، نصب به‌صورت خودکار ادامه می‌یابد.",
                    )
                }
            }
            is InstallLaunchResult.Failed -> {
                pendingInstallAppId = null
                _uiState.update {
                    it.copy(
                        downloadState = DownloadState.Error(appId, result.message),
                        installNotice = null,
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

    fun uninstallApp(app: CatalogApp) {
        val pkg = app.packageName ?: return
        installer.uninstallApp(pkg)
    }

    fun clearDownloadError() {
        pendingInstallAppId = null
        _uiState.update { it.copy(downloadState = DownloadState.Idle, installNotice = null) }
    }

    fun openOtpDialog() {
        _uiState.update {
            it.copy(
                otpUiState = it.otpUiState.copy(
                    isDialogVisible = true,
                    errorMessage = null,
                    infoMessage = null,
                )
            )
        }
    }

    fun dismissOtpDialog() {
        _uiState.update {
            it.copy(otpUiState = it.otpUiState.copy(isDialogVisible = false))
        }
    }

    fun updateOtpPhoneInput(value: String) {
        _uiState.update {
            it.copy(
                otpUiState = it.otpUiState.copy(
                    phoneInput = value,
                    errorMessage = null,
                )
            )
        }
    }

    fun updateOtpCodeInput(value: String) {
        val cleaned = PhoneNumberValidator.normalizeOtp(value)
        _uiState.update {
            it.copy(
                otpUiState = it.otpUiState.copy(
                    otpInput = cleaned,
                    errorMessage = null,
                )
            )
        }
    }

    fun changeOtpPhone() {
        otpCountdownJob?.cancel()
        _uiState.update {
            it.copy(
                otpUiState = it.otpUiState.copy(
                    step = OtpStep.PHONE_ENTRY,
                    otpInput = "",
                    challengeId = "",
                    resendCountdownSec = 0,
                    errorMessage = null,
                    infoMessage = null,
                )
            )
        }
    }

    fun requestOtp() {
        val current = _uiState.value.otpUiState
        if (current.isSubmitting) return
        val normalized = PhoneNumberValidator.normalizeIranMobile(current.phoneInput)
        if (normalized == null) {
            _uiState.update {
                it.copy(
                    otpUiState = it.otpUiState.copy(
                        errorMessage = "شماره موبایل ایران نامعتبر است (مثال: 09123456789).",
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    otpUiState = it.otpUiState.copy(
                        isSubmitting = true,
                        normalizedPhone = normalized,
                        errorMessage = null,
                        infoMessage = null,
                    )
                )
            }
            try {
                val res = otpApiClient.requestOtp(normalized, _uiState.value.proxyPrefix)
                val masked = res.maskedPhone.ifBlank { PhoneNumberValidator.maskIranMobile(normalized) }
                val cooldown = res.resendAfterSec.coerceAtLeast(PhoneNumberValidator.RESEND_COOLDOWN_SEC)
                _uiState.update {
                    it.copy(
                        otpUiState = it.otpUiState.copy(
                            isSubmitting = false,
                            step = OtpStep.OTP_ENTRY,
                            normalizedPhone = normalized,
                            maskedPhone = masked,
                            challengeId = res.challengeId,
                            otpInput = "",
                            resendCountdownSec = cooldown,
                            infoMessage = "کد تأیید ۵ رقمی با پیامک ارسال شد.",
                            errorMessage = null,
                        )
                    )
                }
                startOtpCountdown(cooldown)
            } catch (exc: OtpApiException) {
                val retry = exc.retryAfterSec
                _uiState.update {
                    it.copy(
                        otpUiState = it.otpUiState.copy(
                            isSubmitting = false,
                            errorMessage = exc.message,
                            resendCountdownSec = retry ?: it.otpUiState.resendCountdownSec,
                        )
                    )
                }
                if (retry != null && retry > 0) startOtpCountdown(retry)
            } catch (exc: Exception) {
                _uiState.update {
                    it.copy(
                        otpUiState = it.otpUiState.copy(
                            isSubmitting = false,
                            errorMessage = "خطا در ارتباط با سرور تأیید پیامکی. دوباره تلاش کنید.",
                        )
                    )
                }
            }
        }
    }

    fun verifyOtp() {
        val current = _uiState.value.otpUiState
        if (current.isSubmitting) return
        val code = PhoneNumberValidator.normalizeOtp(current.otpInput)
        if (!PhoneNumberValidator.isValidOtp(code)) {
            _uiState.update {
                it.copy(
                    otpUiState = it.otpUiState.copy(
                        errorMessage = "کد تأیید باید ۵ رقم باشد.",
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    otpUiState = it.otpUiState.copy(
                        isSubmitting = true,
                        errorMessage = null,
                        infoMessage = null,
                    )
                )
            }
            try {
                val res = otpApiClient.verifyOtp(
                    challengeId = current.challengeId,
                    phoneE164 = current.normalizedPhone,
                    code = code,
                    proxyPrefix = _uiState.value.proxyPrefix,
                )
                if (!res.verified || res.sessionToken.isBlank()) {
                    _uiState.update {
                        it.copy(
                            otpUiState = it.otpUiState.copy(
                                isSubmitting = false,
                                errorMessage = "کد تأیید نامعتبر است.",
                            )
                        )
                    }
                    return@launch
                }
                val masked = res.maskedPhone.ifBlank {
                    PhoneNumberValidator.maskIranMobile(current.normalizedPhone)
                }
                otpSessionStore.saveVerifiedSession(res.sessionToken, masked)
                otpCountdownJob?.cancel()
                _uiState.update {
                    it.copy(
                        otpSession = OtpSession(
                            isVerified = true,
                            maskedPhone = masked,
                            sessionToken = res.sessionToken,
                            verifiedAtEpochMs = System.currentTimeMillis(),
                        ),
                        otpUiState = OtpUiState(),
                    )
                }
            } catch (exc: OtpApiException) {
                _uiState.update {
                    it.copy(
                        otpUiState = it.otpUiState.copy(
                            isSubmitting = false,
                            errorMessage = exc.message,
                        )
                    )
                }
            } catch (exc: Exception) {
                _uiState.update {
                    it.copy(
                        otpUiState = it.otpUiState.copy(
                            isSubmitting = false,
                            errorMessage = "خطا در بررسی کد تأیید. دوباره تلاش کنید.",
                        )
                    )
                }
            }
        }
    }

    fun resetVerifiedPhone() {
        viewModelScope.launch {
            otpCountdownJob?.cancel()
            otpSessionStore.clearSession()
            _uiState.update {
                it.copy(
                    otpSession = OtpSession(),
                    otpUiState = OtpUiState(isDialogVisible = true),
                )
            }
        }
    }

    private fun startOtpCountdown(seconds: Int) {
        otpCountdownJob?.cancel()
        otpCountdownJob = viewModelScope.launch {
            var remaining = seconds
            while (remaining > 0) {
                delay(1_000L)
                remaining -= 1
                _uiState.update {
                    it.copy(otpUiState = it.otpUiState.copy(resendCountdownSec = remaining))
                }
            }
        }
    }
}
