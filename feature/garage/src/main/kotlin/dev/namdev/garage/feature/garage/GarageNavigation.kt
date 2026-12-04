package dev.namdev.garage.feature.garage

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable
data object GarageDestination

fun NavGraphBuilder.garageScreen(
    onAddVehicle: () -> Unit,
    onOpenVehicle: (Long) -> Unit,
    onOpenSettings: () -> Unit,
) {
    composable<GarageDestination> { GarageRoute(onAddVehicle, onOpenVehicle, onOpenSettings) }
}
