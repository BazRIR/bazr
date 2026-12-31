package ir.bazr.tv.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CatalogDocument(
    @SerialName("schema_version") val schemaVersion: Int = 1,
    @SerialName("generated_at") val generatedAt: String = "",
    @SerialName("source_repo") val sourceRepo: String = "BazRIR/bazr",
    val categories: List<CategoryEntry> = emptyList(),
    val announcement: CatalogAnnouncement? = null,
    @SerialName("project_contributors") val projectContributors: List<ProjectContributor> = emptyList(),
    val apps: List<CatalogApp> = emptyList(),
)

@Serializable
data class CatalogAnnouncement(
    val id: String = "",
    val enabled: Boolean = false,
    val title: String = "",
    val message: String = "",
    val type: String = "info",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("action_label") val actionLabel: String? = null,
    @SerialName("action_url") val actionUrl: String? = null,
)

@Serializable
data class ProjectContributor(
    val login: String,
    val name: String = "",
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("pr_count") val prCount: Int = 0,
    @SerialName("merged_pr_count") val mergedPrCount: Int = 0,
) {
    val displayName: String get() = name.ifBlank { login }

    fun toCreatorInfo(): CreatorInfo = CreatorInfo(
        login = login,
        name = displayName,
        avatarUrl = avatarUrl,
        htmlUrl = htmlUrl.ifBlank { "https://github.com/$login" },
        isPrimary = false,
        contributions = prCount,
    )
}

@Serializable
data class CategoryEntry(
    val id: String,
    @SerialName("name_fa") val nameFa: String,
)

@Serializable
data class CatalogApp(
    val id: String,
    @SerialName("name_fa") val nameFa: String,
    @SerialName("name_en") val nameEn: String,
    val repo: String,
    @SerialName("package_name") val packageName: String? = null,
    val category: String = "tools",
    @SerialName("description_fa") val descriptionFa: String,
    @SerialName("description_en") val descriptionEn: String? = null,
    @SerialName("icon_url") val iconUrl: String? = null,
    @SerialName("banner_url") val bannerUrl: String? = null,
    val featured: Boolean = false,
    val stars: Int = 0,
    val creator: CreatorInfo? = null,
    val contributors: List<CreatorInfo> = emptyList(),
    val tags: List<String> = emptyList(),
    @SerialName("latest_release") val latestRelease: ReleaseInfo? = null,
    val isCustom: Boolean = false,
) {
    val displayDescription: String
        get() = descriptionFa.ifBlank { descriptionEn.orEmpty() }

    val primaryCreator: CreatorInfo
        get() = creator ?: CreatorInfo(
            login = repo.substringBefore('/'),
            name = repo.substringBefore('/'),
            htmlUrl = "https://github.com/${repo.substringBefore('/')}",
            isPrimary = true,
        )
}

@Serializable
data class CreatorInfo(
    val login: String,
    val name: String = "",
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("is_primary") val isPrimary: Boolean = false,
    val contributions: Int = 0,
) {
    val displayName: String get() = name.ifBlank { login }
}

@Serializable
data class ReleaseInfo(
    val tag: String,
    val version: String,
    val name: String = "",
    @SerialName("published_at") val publishedAt: String = "",
    val changelog: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    val assets: List<ApkAsset> = emptyList(),
)

@Serializable
data class ApkAsset(
    val name: String,
    @SerialName("download_url") val downloadUrl: String,
    @SerialName("size_bytes") val sizeBytes: Long = 0L,
    val abi: String = "universal",
    val sha256: String? = null,
)

data class InstalledAppStatus(
    val installedVersion: String? = null,
    val hasUpdate: Boolean = false,
) {
    val isInstalled: Boolean get() = installedVersion != null
}

@Serializable
data class GitHubReleaseResponse(
    @SerialName("tag_name") val tagName: String = "",
    val name: String? = null,
    @SerialName("published_at") val publishedAt: String? = null,
    val body: String? = null,
    @SerialName("html_url") val htmlUrl: String? = null,
    val assets: List<GitHubAssetResponse> = emptyList(),
)

@Serializable
data class GitHubAssetResponse(
    val name: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
    val size: Long = 0L,
    val digest: String? = null,
)

@Serializable
data class GitHubRepoResponse(
    @SerialName("full_name") val fullName: String = "",
    val name: String = "",
    val description: String? = null,
    @SerialName("stargazers_count") val stargazersCount: Int = 0,
    val owner: GitHubOwnerResponse? = null,
)

@Serializable
data class GitHubOwnerResponse(
    val login: String = "",
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("html_url") val htmlUrl: String? = null,
)

@Serializable
data class GitHubContributorResponse(
    val login: String = "",
    val type: String = "User",
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("html_url") val htmlUrl: String? = null,
    val contributions: Int = 0,
)

@Serializable
data class GitHubPullRequestResponse(
    val user: GitHubPullUserResponse? = null,
    @SerialName("merged_at") val mergedAt: String? = null,
)

@Serializable
data class GitHubPullUserResponse(
    val login: String = "",
    val type: String = "User",
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("html_url") val htmlUrl: String? = null,
)

@Serializable
data class GitHubUserResponse(
    val login: String = "",
    val name: String? = null,
)
