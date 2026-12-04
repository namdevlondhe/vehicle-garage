package dev.namdev.garage

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import dev.namdev.garage.core.domain.UpdateSettingsUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class GarageApplication : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory

    @Inject lateinit var updateSettings: UpdateSettingsUseCase

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** WorkManager is initialised on demand with Hilt's factory, so workers get their dependencies injected. */
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        // Re-applies the background recall check after install, update or a data clear.
        appScope.launch { updateSettings.applySchedule() }
    }
}
