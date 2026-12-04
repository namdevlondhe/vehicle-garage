package dev.namdev.garage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import dev.namdev.garage.feature.addvehicle.AddVehicleDestination
import dev.namdev.garage.feature.addvehicle.addVehicleScreen
import dev.namdev.garage.feature.garage.GarageDestination
import dev.namdev.garage.feature.garage.garageScreen
import dev.namdev.garage.feature.settings.SettingsDestination
import dev.namdev.garage.feature.settings.settingsScreen
import dev.namdev.garage.feature.vehicledetail.VehicleDetailDestination
import dev.namdev.garage.feature.vehicledetail.vehicleDetailScreen

/** The only place that knows every feature: features navigate through callbacks, never to each other. */
@Composable
fun GarageNavHost(openVehicle: Long?, onVehicleOpened: () -> Unit) {
    val nav = rememberNavController()

    LaunchedEffect(openVehicle) {
        if (openVehicle != null) {
            nav.popBackStack(GarageDestination, inclusive = false)
            nav.navigate(VehicleDetailDestination(openVehicle))
            onVehicleOpened()
        }
    }

    NavHost(navController = nav, startDestination = GarageDestination) {
        garageScreen(
            onAddVehicle = { nav.navigate(AddVehicleDestination) },
            onOpenVehicle = { nav.navigate(VehicleDetailDestination(it)) },
            onOpenSettings = { nav.navigate(SettingsDestination) },
        )
        addVehicleScreen(
            onBack = nav::navigateUp,
            onSaved = { id ->
                // Replace the add screen with the new vehicle, so Back returns to the garage.
                nav.navigate(VehicleDetailDestination(id)) {
                    popUpTo(GarageDestination)
                }
            },
        )
        vehicleDetailScreen(onBack = nav::navigateUp)
        settingsScreen(onBack = nav::navigateUp)
    }
}
