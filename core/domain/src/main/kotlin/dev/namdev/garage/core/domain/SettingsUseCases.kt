package dev.namdev.garage.core.domain

import dev.namdev.garage.core.model.ThemePreference
import dev.namdev.garage.core.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class ObserveSettingsUseCase @Inject constructor(private val settings: SettingsRepository) {
    operator fun invoke(): Flow<UserSettings> = settings.settings
}

/** Changes a setting and keeps the background check schedule in line with it. */
class UpdateSettingsUseCase @Inject constructor(
    private val settings: SettingsRepository,
    private val scheduler: RecallCheckScheduler,
) {
    suspend fun setTheme(theme: ThemePreference) = settings.setTheme(theme)

    suspend fun setRecallChecks(enabled: Boolean) {
        settings.setRecallChecks(enabled)
        applySchedule()
    }

    suspend fun setWifiOnly(wifiOnly: Boolean) {
        settings.setWifiOnly(wifiOnly)
        applySchedule()
    }

    fun checkNow() = scheduler.checkNow()

    /** Also called at app start, so the schedule survives updates and data clears. */
    suspend fun applySchedule() {
        val current = settings.settings.first()
        if (current.recallChecks) scheduler.schedule(current.wifiOnly) else scheduler.cancel()
    }
}
