package dev.namdev.garage.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.namdev.garage.core.domain.ObserveSettingsUseCase
import dev.namdev.garage.core.domain.UpdateSettingsUseCase
import dev.namdev.garage.core.model.ThemePreference
import dev.namdev.garage.core.model.UserSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeSettings: ObserveSettingsUseCase,
    private val updateSettings: UpdateSettingsUseCase,
) : ViewModel() {

    /** Null until the stored settings are read, so switches don't flash their defaults. */
    val settings: StateFlow<UserSettings?> = observeSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    fun setTheme(theme: ThemePreference) {
        viewModelScope.launch { updateSettings.setTheme(theme) }
    }

    fun setRecallChecks(enabled: Boolean) {
        viewModelScope.launch { updateSettings.setRecallChecks(enabled) }
    }

    fun checkNow() = updateSettings.checkNow()

    fun setWifiOnly(wifiOnly: Boolean) {
        viewModelScope.launch { updateSettings.setWifiOnly(wifiOnly) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
