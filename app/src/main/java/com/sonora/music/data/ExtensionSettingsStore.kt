package com.sonora.music.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.sonora.extension.api.SettingsStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Persists one extension's settings (including its cookie) in DataStore, namespaced by extension id. */
class ExtensionSettingsStore(
    private val dataStore: DataStore<Preferences>,
    extensionId: String,
) : SettingsStore {

    private val prefix = "ext.$extensionId."

    private fun stringKey(key: String) = stringPreferencesKey(prefix + key)
    private fun boolKey(key: String) = booleanPreferencesKey(prefix + key)

    override fun observeString(key: String): Flow<String?> =
        dataStore.data.map { it[stringKey(key)] }.distinctUntilChanged()

    override suspend fun getString(key: String): String? =
        dataStore.data.first()[stringKey(key)]

    override suspend fun putString(key: String, value: String?) {
        dataStore.edit { prefs ->
            if (value == null) {
                prefs.remove(stringKey(key))
            } else {
                prefs[stringKey(key)] = value
            }
        }
    }

    override suspend fun getBoolean(key: String): Boolean? =
        dataStore.data.first()[boolKey(key)]

    override suspend fun putBoolean(key: String, value: Boolean) {
        dataStore.edit { it[boolKey(key)] = value }
    }
}
