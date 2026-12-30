package ir.bazr.tv.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "bazr_settings")

class SettingsStore(private val context: Context) {
    private val proxyPrefixKey = stringPreferencesKey("proxy_prefix")
    private val cachedCatalogKey = stringPreferencesKey("cached_catalog_json")

    val proxyPrefix: Flow<String> = context.settingsDataStore.data.map { prefs ->
        prefs[proxyPrefixKey].orEmpty()
    }

    val cachedCatalogJson: Flow<String?> = context.settingsDataStore.data.map { prefs ->
        prefs[cachedCatalogKey]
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
}
