package dev.namdev.garage.feature.addvehicle

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable
data object AddVehicleDestination

fun NavGraphBuilder.addVehicleScreen(onBack: () -> Unit, onSaved: (Long) -> Unit) {
    composable<AddVehicleDestination> { AddVehicleRoute(onBack, onSaved) }
}
