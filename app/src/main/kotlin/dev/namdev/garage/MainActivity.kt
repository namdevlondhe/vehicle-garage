package dev.namdev.garage

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import dev.namdev.garage.core.designsystem.GarageTheme
import dev.namdev.garage.core.domain.ObserveSettingsUseCase
import dev.namdev.garage.core.model.ThemePreference
import dev.namdev.garage.core.sync.AndroidRecallNotifier
import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var observeSettings: ObserveSettingsUseCase

    /** Vehicle to open, from a recall notification. Consumed by the nav host. */
    private val openVehicle = MutableStateFlow<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handle(intent)
        setContent {
            val settings by observeSettings().collectAsStateWithLifecycle(initialValue = null)
            val dark = when (settings?.theme) {
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
                else -> isSystemInDarkTheme()
            }
            GarageTheme(darkTheme = dark) {
                val pending by openVehicle.collectAsStateWithLifecycle()
                GarageNavHost(openVehicle = pending, onVehicleOpened = { openVehicle.value = null })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent) {
        val id = intent.getLongExtra(AndroidRecallNotifier.EXTRA_VEHICLE_ID, -1)
        if (id > 0) openVehicle.value = id
    }
}
