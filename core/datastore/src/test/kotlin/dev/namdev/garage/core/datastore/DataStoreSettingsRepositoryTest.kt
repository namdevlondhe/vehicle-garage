package dev.namdev.garage.core.datastore

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import dev.namdev.garage.core.model.ThemePreference
import dev.namdev.garage.core.model.UserSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreSettingsRepositoryTest {
    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun `starts with defaults and keeps what is set`() = runTest {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            tmp.newFile("settings.preferences_pb").also { it.delete() }
        }
        val repository = DataStoreSettingsRepository(store)

        assertEquals(UserSettings(), repository.settings.first())
        repository.setTheme(ThemePreference.DARK)
        repository.setRecallChecks(false)
        repository.setWifiOnly(true)
        assertEquals(
            UserSettings(ThemePreference.DARK, recallChecks = false, wifiOnly = true),
            repository.settings.first(),
        )
    }
}
