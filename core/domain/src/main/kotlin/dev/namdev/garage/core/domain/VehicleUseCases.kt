package dev.namdev.garage.core.domain

import dev.namdev.garage.core.model.GarageItem
import dev.namdev.garage.core.model.NewVehicle
import dev.namdev.garage.core.model.Recall
import dev.namdev.garage.core.model.VehicleDetail
import dev.namdev.garage.core.model.VehicleSpec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** The garage, most pressing first: urgent recalls, then most open recalls, then by name. */
class ObserveGarageUseCase @Inject constructor(private val vehicles: VehicleRepository) {
    operator fun invoke(): Flow<List<GarageItem>> = vehicles.observeGarage().map { items ->
        items.sortedWith(
            compareByDescending<GarageItem> { it.urgent }
                .thenByDescending { it.openRecalls }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.vehicle.nickname },
        )
    }
}

/** Checks the VIN locally, then asks NHTSA what it is. */
class DecodeVinUseCase @Inject constructor(
    private val catalog: CatalogRepository,
    private val vehicles: VehicleRepository,
) {
    suspend operator fun invoke(input: String): Result<VehicleSpec> = appResult {
        val vin = when (val check = VinValidator.check(input)) {
            is VinCheck.Valid -> check.vin
            else -> throw AppError.InvalidVin(check)
        }
        vehicles.findByVin(vin)?.let { throw AppError.AlreadyInGarage(it.id) }
        catalog.decodeVin(vin)
    }
}

/**
 * Saves a vehicle, then fetches its recalls. A failed recall fetch does not fail the save: the detail screen
 * shows the error and lets the user retry.
 */
class AddVehicleUseCase @Inject constructor(
    private val vehicles: VehicleRepository,
    private val recalls: RecallRepository,
) {
    suspend operator fun invoke(vehicle: NewVehicle): Result<Long> = appResult {
        vehicle.spec?.let { spec -> vehicles.findByVin(spec.vin)?.let { throw AppError.AlreadyInGarage(it.id) } }
        val named = vehicle.copy(
            nickname = vehicle.nickname.trim().ifEmpty { "${vehicle.year} ${vehicle.make} ${vehicle.model}" },
        )
        val id = vehicles.add(named)
        runCatching { recalls.refresh(id) }
        id
    }
}

class RemoveVehicleUseCase @Inject constructor(private val vehicles: VehicleRepository) {
    suspend operator fun invoke(id: Long) = vehicles.remove(id)
}

class RenameVehicleUseCase @Inject constructor(private val vehicles: VehicleRepository) {
    suspend operator fun invoke(id: Long, nickname: String) {
        if (nickname.isNotBlank()) vehicles.rename(id, nickname.trim())
    }
}

/**
 * A vehicle with its recalls in reading order: open before acknowledged, urgent first, newest first.
 * Emits null once the vehicle is deleted.
 */
class ObserveVehicleDetailUseCase @Inject constructor(
    private val vehicles: VehicleRepository,
    private val recalls: RecallRepository,
) {
    operator fun invoke(id: Long): Flow<VehicleDetail?> =
        combine(vehicles.observeVehicle(id), recalls.observeRecalls(id)) { vehicle, list ->
            vehicle?.let {
                VehicleDetail(
                    it,
                    list.sortedWith(
                        compareBy<Recall> { recall -> recall.acknowledged }
                            .thenByDescending { recall -> recall.urgent }
                            .thenByDescending { recall -> recall.reportedOn },
                    ),
                )
            }
        }
}
