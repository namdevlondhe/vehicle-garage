package dev.namdev.garage.feature.vehicledetail

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable
data class VehicleDetailDestination(val vehicleId: Long)

fun NavGraphBuilder.vehicleDetailScreen(onBack: () -> Unit) {
    composable<VehicleDetailDestination> { VehicleDetailRoute(onBack) }
}
