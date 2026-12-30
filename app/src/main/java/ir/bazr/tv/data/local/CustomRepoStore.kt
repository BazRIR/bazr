package ir.bazr.tv.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.customReposDataStore by preferencesDataStore(name = "bazr_custom_repos")

class CustomRepoStore(private val context: Context) {
    private val reposKey = stringSetPreferencesKey("custom_repos")

    val customRepos: Flow<Set<String>> = context.customReposDataStore.data.map { prefs ->
        prefs[reposKey].orEmpty()
    }

    suspend fun addRepo(repo: String) {
        context.customReposDataStore.edit { prefs ->
            val current = prefs[reposKey].orEmpty().toMutableSet()
            current.add(repo)
            prefs[reposKey] = current
        }
    }

    suspend fun removeRepo(repo: String) {
        context.customReposDataStore.edit { prefs ->
            val current = prefs[reposKey].orEmpty().toMutableSet()
            current.remove(repo)
            prefs[reposKey] = current
        }
    }
}
