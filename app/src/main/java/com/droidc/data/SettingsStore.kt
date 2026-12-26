package com.droidc.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.droidc.core.design.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "droidcode_settings")

/**
 * App preferences (theme, onboarding, provider selection, key/PAT presence).
 * Secrets themselves are never stored here in Phase 2 — only "present" flags.
 */
class SettingsStore(private val context: Context) {

    private object Keys {
        val theme = stringPreferencesKey("theme_mode")
        val onboarded = booleanPreferencesKey("onboarded")
        val provider = intPreferencesKey("provider")
        val hasKey = booleanPreferencesKey("has_api_key")
        val hasPat = booleanPreferencesKey("has_github_pat")
        val project = stringPreferencesKey("project")
    }

    val theme: Flow<ThemeMode> = context.dataStore.data.map { p -> ThemeMode.fromName(p[Keys.theme]) }
    val onboarded: Flow<Boolean> = context.dataStore.data.map { p -> p[Keys.onboarded] ?: false }
    val provider: Flow<Int> = context.dataStore.data.map { p -> p[Keys.provider] ?: 0 }
    val hasKey: Flow<Boolean> = context.dataStore.data.map { p -> p[Keys.hasKey] ?: false }
    val hasPat: Flow<Boolean> = context.dataStore.data.map { p -> p[Keys.hasPat] ?: false }
    val project: Flow<String> = context.dataStore.data.map { p -> p[Keys.project] ?: "task-api" }

    suspend fun setTheme(mode: ThemeMode) = context.dataStore.edit { it[Keys.theme] = mode.name }
    suspend fun setOnboarded() = context.dataStore.edit { it[Keys.onboarded] = true }
    suspend fun setProvider(index: Int) = context.dataStore.edit { it[Keys.provider] = index }
    suspend fun setHasKey(present: Boolean) = context.dataStore.edit { it[Keys.hasKey] = present }
    suspend fun setHasPat(present: Boolean) = context.dataStore.edit { it[Keys.hasPat] = present }
    suspend fun setProject(name: String) = context.dataStore.edit { it[Keys.project] = name }
}
