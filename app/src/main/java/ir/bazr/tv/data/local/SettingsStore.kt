package ir.bazr.tv.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "bazr_settings")

class SettingsStore(private val context: Context) {
    private val proxyPrefixKey = stringPreferencesKey("proxy_prefix")
    private val cachedCatalogKey = stringPreferencesKey("cached_catalog_json")
    private val onboardingCompletedKey = booleanPreferencesKey("onboarding_completed")
    private val recentSearchesKey = stringPreferencesKey("recent_searches")
    private val seenAnnouncementIdsKey = stringSetPreferencesKey("seen_announcement_ids")

    val proxyPrefix: Flow<String> = context.settingsDataStore.data.map { prefs ->
        prefs[proxyPrefixKey].orEmpty()
    }

    val cachedCatalogJson: Flow<String?> = context.settingsDataStore.data.map { prefs ->
        prefs[cachedCatalogKey]
    }

    val onboardingCompleted: Flow<Boolean> = context.settingsDataStore.data.map { prefs ->
        prefs[onboardingCompletedKey] ?: false
    }

    val seenAnnouncementIds: Flow<Set<String>> = context.settingsDataStore.data.map { prefs ->
        prefs[seenAnnouncementIdsKey].orEmpty()
    }

    val recentSearches: Flow<List<String>> = context.settingsDataStore.data.map { prefs ->
        prefs[recentSearchesKey]
            .orEmpty()
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    suspend fun setProxyPrefix(value: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[proxyPrefixKey] = value.trim()
        }
    }

    suspend fun saveCachedCatalogJson(rawJson: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[cachedCatalogKey] = rawJson
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[onboardingCompletedKey] = completed
        }
    }

    suspend fun addRecentSearch(query: String, maxItems: Int = 6) {
        val cleaned = query.trim()
        if (cleaned.length < 2) return
        context.settingsDataStore.edit { prefs ->
            val current = prefs[recentSearchesKey]
                .orEmpty()
                .split("\n")
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.equals(cleaned, ignoreCase = true) }
            val updated = (listOf(cleaned) + current).take(maxItems)
            prefs[recentSearchesKey] = updated.joinToString("\n")
        }
    }

    suspend fun clearRecentSearches() {
        context.settingsDataStore.edit { prefs ->
            prefs.remove(recentSearchesKey)
        }
    }

    suspend fun markAnnouncementSeen(id: String) {
        val cleaned = id.trim()
        if (cleaned.isEmpty()) return
        context.settingsDataStore.edit { prefs ->
            val current = prefs[seenAnnouncementIdsKey].orEmpty()
            prefs[seenAnnouncementIdsKey] = current + cleaned
        }
    }
}
