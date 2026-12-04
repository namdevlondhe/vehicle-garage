package dev.namdev.garage.core.domain

import dev.namdev.garage.core.model.Recall
import dev.namdev.garage.core.model.Vehicle
import javax.inject.Inject

class RefreshRecallsUseCase @Inject constructor(private val recalls: RecallRepository) {
    suspend operator fun invoke(vehicleId: Long): Result<List<Recall>> = appResult { recalls.refresh(vehicleId) }
}

class AcknowledgeRecallUseCase @Inject constructor(private val recalls: RecallRepository) {
    suspend operator fun invoke(vehicleId: Long, campaign: String, acknowledged: Boolean) =
        recalls.acknowledge(vehicleId, campaign, acknowledged)
}

/** What a background check found. */
data class RecallCheckReport(
    val newRecalls: Map<Vehicle, List<Recall>>,
    /** Vehicles whose check failed; the next run tries again. */
    val failed: List<Vehicle>,
) {
    val newCount: Int get() = newRecalls.values.sumOf { it.size }
}

/** Refreshes every vehicle, one failure not stopping the rest. Used by the periodic background check. */
class CheckAllRecallsUseCase @Inject constructor(
    private val vehicles: VehicleRepository,
    private val recalls: RecallRepository,
) {
    suspend operator fun invoke(): RecallCheckReport {
        val found = linkedMapOf<Vehicle, List<Recall>>()
        val failed = mutableListOf<Vehicle>()
        for (vehicle in vehicles.vehicles()) {
            appResult { recalls.refresh(vehicle.id) }
                .onSuccess { if (it.isNotEmpty()) found[vehicle] = it }
                .onFailure { failed += vehicle }
        }
        return RecallCheckReport(found, failed)
    }
}
