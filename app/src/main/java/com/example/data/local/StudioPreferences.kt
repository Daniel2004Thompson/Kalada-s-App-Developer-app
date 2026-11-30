package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(name = "kalada_studio_prefs")

data class StudioSettingsSnapshot(
    val authToken: String = "",
    val refreshToken: String = "",
    val userEmail: String = "",
    val userDisplayName: String = "",
    val githubUsername: String = "",
    val githubToken: String = "",
    val pendingPkceVerifier: String = "",
    val baseUrl: String = BuildConfig.DEFAULT_BASE_URL,
    val supabaseUrl: String = BuildConfig.SUPABASE_URL,
    val supabaseAnonKey: String = "",
    val supabasePublicKey: String = "",
    val defaultDeveloperMode: Boolean = false,
    val darkThemeEnabled: Boolean = true
) {
    val isLoggedIn: Boolean get() = authToken.isNotBlank()

    val effectiveAnonKey: String
        get() = supabaseAnonKey.takeIf { it.isNotBlank() }
            ?: BuildConfig.SUPABASE_ANON_KEY.takeIf {
                it.isNotBlank() && it != "MY_SUPABASE_ANON_KEY"
            }.orEmpty()

    val effectivePublicKey: String
        get() = supabasePublicKey.takeIf { it.isNotBlank() }
            ?: BuildConfig.SUPABASE_PUBLIC_KEY.takeIf {
                it.isNotBlank() && it != "MY_SUPABASE_PUBLIC_KEY"
            }.orEmpty()
}

class StudioPreferences(private val context: Context) {

    private object Keys {
        val AUTH_TOKEN = stringPreferencesKey("auth_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val USER_NAME = stringPreferencesKey("user_name")
        val GITHUB_USERNAME = stringPreferencesKey("github_username")
        val GITHUB_TOKEN = stringPreferencesKey("github_token")
        val PENDING_PKCE_VERIFIER = stringPreferencesKey("pending_pkce_verifier")
        val BASE_URL = stringPreferencesKey("base_url")
        val SUPABASE_URL = stringPreferencesKey("supabase_url")
        val SUPABASE_ANON_KEY = stringPreferencesKey("supabase_anon_key")
        val SUPABASE_PUBLIC_KEY = stringPreferencesKey("supabase_public_key")
        val DEFAULT_DEVELOPER_MODE = booleanPreferencesKey("default_developer_mode")
        val DARK_THEME_ENABLED = booleanPreferencesKey("dark_theme_enabled")
    }

    val settingsFlow: Flow<StudioSettingsSnapshot> = context.studioDataStore.data.map { prefs ->
        StudioSettingsSnapshot(
            authToken = prefs[Keys.AUTH_TOKEN] ?: "",
            refreshToken = prefs[Keys.REFRESH_TOKEN] ?: "",
            userEmail = prefs[Keys.USER_EMAIL] ?: "",
            userDisplayName = prefs[Keys.USER_NAME] ?: "",
            githubUsername = prefs[Keys.GITHUB_USERNAME] ?: "",
            githubToken = prefs[Keys.GITHUB_TOKEN] ?: "",
            pendingPkceVerifier = prefs[Keys.PENDING_PKCE_VERIFIER] ?: "",
            baseUrl = prefs[Keys.BASE_URL] ?: BuildConfig.DEFAULT_BASE_URL,
            supabaseUrl = prefs[Keys.SUPABASE_URL] ?: BuildConfig.SUPABASE_URL,
            supabaseAnonKey = prefs[Keys.SUPABASE_ANON_KEY] ?: "",
            supabasePublicKey = prefs[Keys.SUPABASE_PUBLIC_KEY] ?: "",
            defaultDeveloperMode = prefs[Keys.DEFAULT_DEVELOPER_MODE] ?: false,
            darkThemeEnabled = prefs[Keys.DARK_THEME_ENABLED] ?: true
        )
    }

    suspend fun saveSession(
        token: String,
        refreshToken: String?,
        email: String,
        displayName: String,
        githubUsername: String?
    ) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.AUTH_TOKEN] = token
            if (!refreshToken.isNullOrBlank()) {
                prefs[Keys.REFRESH_TOKEN] = refreshToken
            }
            prefs[Keys.USER_EMAIL] = email
            prefs[Keys.USER_NAME] = displayName
            if (githubUsername != null) {
                prefs[Keys.GITHUB_USERNAME] = githubUsername
            }
        }
    }

    suspend fun updateUserEmail(newEmail: String) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.USER_EMAIL] = newEmail
        }
    }

    suspend fun saveSupabaseKeys(
        supabaseUrl: String?,
        anonKey: String?,
        publicKey: String?
    ) {
        context.studioDataStore.edit { prefs ->
            if (!supabaseUrl.isNullOrBlank()) {
                prefs[Keys.SUPABASE_URL] = supabaseUrl.trim()
            }
            if (!anonKey.isNullOrBlank()) {
                prefs[Keys.SUPABASE_ANON_KEY] = anonKey.trim()
            }
            if (!publicKey.isNullOrBlank()) {
                prefs[Keys.SUPABASE_PUBLIC_KEY] = publicKey.trim()
            }
        }
    }

    suspend fun saveGitHubUsername(username: String) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.GITHUB_USERNAME] = username
        }
    }

    suspend fun saveGitHubConnection(username: String, token: String?) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.GITHUB_USERNAME] = username
            if (token == null) {
                prefs.remove(Keys.GITHUB_TOKEN)
            } else if (token.isNotBlank()) {
                prefs[Keys.GITHUB_TOKEN] = token
            }
        }
    }

    suspend fun savePendingPkceVerifier(verifier: String) {
        context.studioDataStore.edit { prefs ->
            if (verifier.isBlank()) {
                prefs.remove(Keys.PENDING_PKCE_VERIFIER)
            } else {
                prefs[Keys.PENDING_PKCE_VERIFIER] = verifier
            }
        }
    }

    suspend fun clearSession() {
        context.studioDataStore.edit { prefs ->
            prefs.remove(Keys.AUTH_TOKEN)
            prefs.remove(Keys.REFRESH_TOKEN)
            prefs.remove(Keys.USER_EMAIL)
            prefs.remove(Keys.USER_NAME)
            prefs.remove(Keys.GITHUB_USERNAME)
            prefs.remove(Keys.GITHUB_TOKEN)
            prefs.remove(Keys.PENDING_PKCE_VERIFIER)
        }
    }

    suspend fun setBaseUrl(url: String) {
        val normalized = url.trim().ifBlank { BuildConfig.DEFAULT_BASE_URL }
        context.studioDataStore.edit { prefs ->
            prefs[Keys.BASE_URL] = normalized
        }
    }

    suspend fun setDefaultDeveloperMode(enabled: Boolean) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_DEVELOPER_MODE] = enabled
        }
    }

    suspend fun setDarkThemeEnabled(enabled: Boolean) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.DARK_THEME_ENABLED] = enabled
        }
    }
}
