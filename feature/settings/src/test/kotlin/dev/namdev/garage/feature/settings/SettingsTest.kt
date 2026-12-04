package dev.namdev.garage.feature.settings

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.namdev.garage.core.domain.ObserveSettingsUseCase
import dev.namdev.garage.core.domain.UpdateSettingsUseCase
import dev.namdev.garage.core.model.ThemePreference
import dev.namdev.garage.core.testing.FakeRecallCheckScheduler
import dev.namdev.garage.core.testing.FakeSettingsRepository
import dev.namdev.garage.core.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class SettingsTest {
    @get:Rule
    val main = MainDispatcherRule()

    @get:Rule
    val compose = createComposeRule()

    private val repository = FakeSettingsRepository()
    private val scheduler = FakeRecallCheckScheduler()
    private val viewModel = SettingsViewModel(
        ObserveSettingsUseCase(repository),
        UpdateSettingsUseCase(repository, scheduler),
    )

    @Test
    fun `switches and theme choices update settings and the schedule`() {
        compose.setContent {
            val settings by viewModel.settings.collectAsState()
            SettingsScreen(
                settings,
                {},
                viewModel::setTheme,
                viewModel::setRecallChecks,
                viewModel::setWifiOnly,
                viewModel::checkNow,
            )
        }
        compose.onNodeWithText("Only on Wi-Fi").performClick()
        assertEquals(true, scheduler.scheduledWifiOnly)

        compose.onNodeWithText("Dark").performClick()
        compose.onNodeWithText("Dark").assertIsSelected()
        assertEquals(ThemePreference.DARK, repository.settings.value.theme)

        compose.onNodeWithText("Check all vehicles now").performClick()
        compose.onNodeWithText("Checking in the background…").assertExists()
        assertEquals(1, scheduler.checkNowCount)

        compose.onNodeWithText("Check for new recalls").performClick()
        assertNull(scheduler.scheduledWifiOnly)
        compose.onNodeWithText("Only on Wi-Fi").assertIsNotEnabled()
    }
}
