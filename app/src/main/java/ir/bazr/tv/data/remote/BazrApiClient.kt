package ir.bazr.tv.data.remote

import ir.bazr.tv.data.model.ApkAsset
import ir.bazr.tv.data.model.CatalogApp
import ir.bazr.tv.data.model.CatalogDocument
import ir.bazr.tv.data.model.CreatorInfo
import ir.bazr.tv.data.model.GitHubContributorResponse
import ir.bazr.tv.data.model.GitHubPullRequestResponse
import ir.bazr.tv.data.model.GitHubReleaseResponse
import ir.bazr.tv.data.model.GitHubRepoResponse
import ir.bazr.tv.data.model.GitHubUserResponse
import ir.bazr.tv.data.model.ProjectContributor
import ir.bazr.tv.data.model.ReleaseInfo
import ir.bazr.tv.domain.AbiSelector
import ir.bazr.tv.domain.ApkDownloadUrlValidator
import ir.bazr.tv.domain.ProxyUrlRewriter
import ir.bazr.tv.domain.SelfUpdatePolicy
import ir.bazr.tv.domain.Sha256Verifier
import ir.bazr.tv.domain.VersionComparator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

class BazrApiClient(
    private val httpClient: OkHttpClient = defaultHttpClient(),
    private val json: Json = defaultJson(),
) {
    suspend fun fetchCatalog(catalogUrl: String, proxyPrefix: String): Pair<CatalogDocument, String> =
        withContext(Dispatchers.IO) {
            val url = ProxyUrlRewriter.rewrite(catalogUrl, proxyPrefix)
            val body = getString(url)
            val doc = json.decodeFromString(CatalogDocument.serializer(), body)
            doc to body
        }

    suspend fun fetchLatestRelease(repo: String, proxyPrefix: String): ReleaseInfo? =
        withContext(Dispatchers.IO) {
            val apiUrl = ProxyUrlRewriter.rewrite(
                "https://api.github.com/repos/$repo/releases/latest",
                proxyPrefix
            )
            val raw = getString(apiUrl)
            val parsed = json.decodeFromString(GitHubReleaseResponse.serializer(), raw)
            if (parsed.tagName.isBlank()) return@withContext null

            val assets = parsed.assets
                .filter { it.name.endsWith(".apk", ignoreCase = true) && it.browserDownloadUrl.isNotBlank() }
                .map { asset ->
                    val inlineDigest = Sha256Verifier.parseDigestField(asset.digest)
                    val resolvedSha256 = inlineDigest ?: run {
                        val checksumAsset = SelfUpdatePolicy.findChecksumAsset(asset.name, parsed.assets)
                        if (checksumAsset != null) {
                            fetchSiblingSha256(
                                originalUrl = checksumAsset.browserDownloadUrl,
                                expectedFileName = asset.name,
                                proxyPrefix = proxyPrefix,
                            )
                        } else {
                            null
                        }
                    }
                    ApkAsset(
                        name = asset.name,
                        downloadUrl = asset.browserDownloadUrl,
                        sizeBytes = asset.size,
                        abi = AbiSelector.inferAbi(asset.name),
                        sha256 = resolvedSha256,
                    )
                }

            ReleaseInfo(
                tag = parsed.tagName,
                version = VersionComparator.normalize(parsed.tagName),
                name = parsed.name.orEmpty().ifBlank { parsed.tagName },
                publishedAt = parsed.publishedAt.orEmpty(),
                changelog = parsed.body.orEmpty().take(1500),
                htmlUrl = parsed.htmlUrl.orEmpty(),
                assets = assets,
            )
        }

    suspend fun fetchCustomRepoApp(repo: String, proxyPrefix: String): CatalogApp =
        withContext(Dispatchers.IO) {
            val repoUrl = ProxyUrlRewriter.rewrite("https://api.github.com/repos/$repo", proxyPrefix)
            val meta = runCatching {
                json.decodeFromString(GitHubRepoResponse.serializer(), getString(repoUrl))
            }.getOrNull()

            val release = runCatching { fetchLatestRelease(repo, proxyPrefix) }.getOrNull()
            val fallbackName = repo.substringAfter("/")
            val ownerLogin = meta?.owner?.login?.ifBlank { repo.substringBefore("/") }
                ?: repo.substringBefore("/")
            val primaryCreator = CreatorInfo(
                login = ownerLogin,
                name = ownerLogin,
                avatarUrl = meta?.owner?.avatarUrl,
                htmlUrl = meta?.owner?.htmlUrl?.ifBlank { "https://github.com/$ownerLogin" }
                    ?: "https://github.com/$ownerLogin",
                isPrimary = true,
            )
            val contributors = runCatching {
                val url = ProxyUrlRewriter.rewrite(
                    "https://api.github.com/repos/$repo/contributors?per_page=8",
                    proxyPrefix
                )
                val list = json.decodeFromString(
                    kotlinx.serialization.builtins.ListSerializer(GitHubContributorResponse.serializer()),
                    getString(url)
                )
                list.filter {
                    it.login.isNotBlank() &&
                        !it.login.equals(ownerLogin, ignoreCase = true) &&
                        !it.type.equals("Bot", ignoreCase = true) &&
                        !it.login.endsWith("[bot]", ignoreCase = true)
                }.take(6).map {
                    CreatorInfo(
                        login = it.login,
                        name = it.login,
                        avatarUrl = it.avatarUrl,
                        htmlUrl = it.htmlUrl ?: "https://github.com/${it.login}",
                        isPrimary = false,
                        contributions = it.contributions,
                    )
                }
            }.getOrDefault(emptyList())

            CatalogApp(
                id = "custom-${repo.lowercase().replace('/', '-')}",
                nameFa = meta?.name?.ifBlank { fallbackName } ?: fallbackName,
                nameEn = meta?.fullName?.ifBlank { repo } ?: repo,
                repo = repo,
                category = "tools",
                descriptionFa = meta?.description.orEmpty().ifBlank { "مخزن شخصی اضافه‌شده از گیت‌هاب: $repo" },
                descriptionEn = meta?.description,
                iconUrl = meta?.owner?.avatarUrl,
                featured = false,
                stars = meta?.stargazersCount ?: 0,
                creator = primaryCreator,
                contributors = contributors,
                tags = listOf("github", "custom"),
                latestRelease = release,
                isCustom = true,
            )
        }

    suspend fun fetchProjectContributors(
        repo: String,
        proxyPrefix: String,
        maxPages: Int = 3,
    ): List<ProjectContributor> = withContext(Dispatchers.IO) {
        val pulls = mutableListOf<GitHubPullRequestResponse>()
        for (page in 1..maxPages) {
            val url = ProxyUrlRewriter.rewrite(
                "https://api.github.com/repos/$repo/pulls?state=all&per_page=100&page=$page",
                proxyPrefix,
            )
            val batch = json.decodeFromString(
                kotlinx.serialization.builtins.ListSerializer(GitHubPullRequestResponse.serializer()),
                getString(url),
            )
            if (batch.isEmpty()) break
            pulls.addAll(batch)
            if (batch.size < 100) break
        }

        data class MutableStats(
            val login: String,
            val avatarUrl: String?,
            val htmlUrl: String,
            var prCount: Int = 0,
            var mergedPrCount: Int = 0,
        )

        val stats = linkedMapOf<String, MutableStats>()
        for (pr in pulls) {
            val user = pr.user ?: continue
            val login = user.login.trim()
            if (login.isEmpty()) continue
            if (user.type.equals("Bot", ignoreCase = true) || login.endsWith("[bot]", ignoreCase = true)) {
                continue
            }
            val key = login.lowercase()
            val entry = stats.getOrPut(key) {
                MutableStats(
                    login = login,
                    avatarUrl = user.avatarUrl,
                    htmlUrl = user.htmlUrl?.ifBlank { "https://github.com/$login" }
                        ?: "https://github.com/$login",
                )
            }
            entry.prCount += 1
            if (!pr.mergedAt.isNullOrBlank()) {
                entry.mergedPrCount += 1
            }
        }

        val resolved = stats.values.map { entry ->
            val displayName = runCatching {
                val userUrl = ProxyUrlRewriter.rewrite(
                    "https://api.github.com/users/${entry.login}",
                    proxyPrefix,
                )
                val profile = json.decodeFromString(GitHubUserResponse.serializer(), getString(userUrl))
                profile.name?.trim().orEmpty().ifBlank { entry.login }
            }.getOrDefault(entry.login)

            ProjectContributor(
                login = entry.login,
                name = displayName,
                avatarUrl = entry.avatarUrl,
                htmlUrl = entry.htmlUrl,
                prCount = entry.prCount,
                mergedPrCount = entry.mergedPrCount,
            )
        }

        resolved.sortedWith(
            compareByDescending<ProjectContributor> { it.prCount }
                .thenByDescending { it.mergedPrCount }
                .thenBy { it.login.lowercase() }
        )
    }

    suspend fun testConnection(targetUrl: String, proxyPrefix: String): Result<Long> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = ProxyUrlRewriter.rewrite(targetUrl, proxyPrefix)
                val start = System.currentTimeMillis()
                val request = Request.Builder()
                    .url(url)
                    .head()
                    .header("User-Agent", "BazR-TV/0.1")
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful && response.code != 405) {
                        throw IOException("کد پاسخ ناموفق: ${response.code}")
                    }
                }
                System.currentTimeMillis() - start
            }
        }

    private fun fetchSiblingSha256(
        originalUrl: String,
        expectedFileName: String,
        proxyPrefix: String,
    ): String? = runCatching {
        val finalUrl = ProxyUrlRewriter.rewrite(originalUrl, proxyPrefix)
        if (!ApkDownloadUrlValidator.isAllowedDownload(originalUrl, finalUrl, proxyPrefix)) {
            return@runCatching null
        }
        val secureClient = httpClient.newBuilder().followSslRedirects(false).build()
        val request = Request.Builder()
            .url(finalUrl)
            .header("User-Agent", "BazR-TV/0.1")
            .build()
        secureClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@runCatching null
            val body = response.body ?: return@runCatching null
            val limitedBytes = body.byteStream().use { input ->
                val maxBytes = 64 * 1024
                val buffer = ByteArray(maxBytes)
                var total = 0
                while (total < maxBytes) {
                    val read = input.read(buffer, total, maxBytes - total)
                    if (read <= 0) break
                    total += read
                }
                buffer.copyOf(total)
            }
            Sha256Verifier.parseSha256File(limitedBytes.toString(Charsets.UTF_8), expectedFileName)
        }
    }.getOrNull()

    private fun getString(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json, application/json")
            .header("User-Agent", "BazR-TV/0.1")
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code} for $url")
            }
            return response.body?.string() ?: throw IOException("Empty response from $url")
        }
    }

    companion object {
        fun defaultJson(): Json = Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }

        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }
}
