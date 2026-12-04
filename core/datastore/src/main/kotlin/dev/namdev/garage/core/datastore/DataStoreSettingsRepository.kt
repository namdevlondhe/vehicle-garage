package dev.namdev.garage.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.namdev.garage.core.domain.SettingsRepository
import dev.namdev.garage.core.model.ThemePreference
import dev.namdev.garage.core.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsStore by preferencesDataStore(name = "settings")

/** Settings in Preferences DataStore. A corrupt or unreadable file falls back to the defaults. */
class DataStoreSettingsRepository @Inject constructor(
    private val store: DataStore<Preferences>,
) : SettingsRepository {

    override val settings: Flow<UserSettings> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            val defaults = UserSettings()
            UserSettings(
                theme = ThemePreference.entries.find { it.name == prefs[THEME] } ?: defaults.theme,
                recallChecks = prefs[RECALL_CHECKS] ?: defaults.recallChecks,
                wifiOnly = prefs[WIFI_ONLY] ?: defaults.wifiOnly,
            )
        }

    override suspend fun setTheme(theme: ThemePreference) {
        store.edit { it[THEME] = theme.name }
    }

    override suspend fun setRecallChecks(enabled: Boolean) {
        store.edit { it[RECALL_CHECKS] = enabled }
    }

    override suspend fun setWifiOnly(wifiOnly: Boolean) {
        store.edit { it[WIFI_ONLY] = wifiOnly }
    }

    private companion object {
        val THEME = stringPreferencesKey("theme")
        val RECALL_CHECKS = booleanPreferencesKey("recall_checks")
        val WIFI_ONLY = booleanPreferencesKey("wifi_only")
    }
}

@Module
@InstallIn(SingletonComponent::class)
internal abstract class DataStoreModule {
    @Binds
    abstract fun bindSettings(impl: DataStoreSettingsRepository): SettingsRepository

    companion object {
        @Provides
        @Singleton
        fun store(@ApplicationContext context: Context): DataStore<Preferences> = context.settingsStore
    }
}
