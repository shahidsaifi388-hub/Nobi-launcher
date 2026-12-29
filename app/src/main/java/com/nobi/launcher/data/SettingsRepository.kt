package com.nobi.launcher.data

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.store by preferencesDataStore(
    name = "nobi",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

class SettingsRepository(private val context: Context) {
    val settings: Flow<AppSettings> = context.store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { decode(it) }

    suspend fun update(change: (AppSettings) -> AppSettings) {
        try {
            context.store.edit { prefs ->
                SettingsCodec.encode(change(decode(prefs))).forEach { (k, v) -> prefs[stringPreferencesKey(k)] = v }
            }
        } catch (e: IOException) {
            // Keep the previous settings when the disk write fails.
        }
    }

    private fun decode(p: Preferences) =
        SettingsCodec.decode(p.asMap().entries.associate { it.key.name to it.value.toString() })
}
