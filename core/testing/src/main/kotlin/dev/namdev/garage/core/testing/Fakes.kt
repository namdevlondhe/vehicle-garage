package dev.namdev.garage.core.testing

import dev.namdev.garage.core.domain.AppError
import dev.namdev.garage.core.domain.CatalogRepository
import dev.namdev.garage.core.domain.RecallCheckScheduler
import dev.namdev.garage.core.domain.RecallRepository
import dev.namdev.garage.core.domain.SettingsRepository
import dev.namdev.garage.core.domain.VehicleRepository
import dev.namdev.garage.core.model.GarageItem
import dev.namdev.garage.core.model.Make
import dev.namdev.garage.core.model.NewVehicle
import dev.namdev.garage.core.model.Recall
import dev.namdev.garage.core.model.ThemePreference
import dev.namdev.garage.core.model.UserSettings
import dev.namdev.garage.core.model.Vehicle
import dev.namdev.garage.core.model.VehicleSpec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * In-memory recalls. [published] plays NHTSA: what a refresh would download for a vehicle ID.
 * Set [failWith] to make refreshes fail.
 */
class FakeRecallRepository : RecallRepository {
    val published = mutableMapOf<Long, List<Recall>>()
    val stored = MutableStateFlow<Map<Long, List<Recall>>>(emptyMap())
    private val checked = mutableSetOf<Long>()
    var failWith: Exception? = null
    var refreshCount = 0
        private set

    override fun observeRecalls(vehicleId: Long): Flow<List<Recall>> = stored.map { it[vehicleId].orEmpty() }

    override suspend fun refresh(vehicleId: Long): List<Recall> {
        refreshCount++
        failWith?.let { throw it }
        val before = stored.value[vehicleId].orEmpty()
        val acknowledged = before.filter { it.acknowledged }.map { it.campaign }.toSet()
        val fresh = published[vehicleId].orEmpty().map { it.copy(acknowledged = it.campaign in acknowledged) }
        stored.update { it + (vehicleId to fresh) }
        val firstCheck = checked.add(vehicleId)
        val known = before.map { it.campaign }.toSet()
        return if (firstCheck) emptyList() else fresh.filter { it.campaign !in known }
    }

    override suspend fun acknowledge(vehicleId: Long, campaign: String, acknowledged: Boolean) {
        stored.update { all ->
            all + (vehicleId to all[vehicleId].orEmpty().map {
                if (it.campaign == campaign) it.copy(acknowledged = acknowledged) else it
            })
        }
    }
}

class FakeVehicleRepository(private val recalls: FakeRecallRepository = FakeRecallRepository()) : VehicleRepository {
    val vehicles = MutableStateFlow<List<Vehicle>>(emptyList())
    private var nextId = 1L

    override fun observeGarage(): Flow<List<GarageItem>> = combine(vehicles, recalls.stored) { list, stored ->
        list.map { vehicle ->
            val open = stored[vehicle.id].orEmpty().filterNot { it.acknowledged }
            GarageItem(vehicle, open.size, open.any { it.urgent })
        }
    }

    override fun observeVehicle(id: Long): Flow<Vehicle?> = vehicles.map { list -> list.find { it.id == id } }

    override suspend fun vehicles(): List<Vehicle> = vehicles.value

    override suspend fun findByVin(vin: String): Vehicle? = vehicles.value.find { it.vin == vin }

    override suspend fun add(vehicle: NewVehicle): Long {
        val id = nextId++
        vehicles.update {
            it + Vehicle(
                id,
                vehicle.nickname,
                vehicle.make,
                vehicle.model,
                vehicle.year,
                vehicle.spec?.vin,
                vehicle.spec,
            )
        }
        return id
    }

    override suspend fun rename(id: Long, nickname: String) =
        vehicles.update { list -> list.map { if (it.id == id) it.copy(nickname = nickname) else it } }

    override suspend fun remove(id: Long) = vehicles.update { list -> list.filterNot { it.id == id } }
}

class FakeCatalogRepository : CatalogRepository {
    val specs = mutableMapOf(TestData.ACCORD_VIN to TestData.accordSpec)
    var makes = listOf(Make(474, "HONDA"), Make(448, "TOYOTA"), Make(460, "FORD"), Make(1, "DAIHONDA"))
    val models = mutableMapOf(("HONDA" to 2003) to listOf("Civic", "Accord", "Accord", "Pilot"))
    var failWith: Exception? = null

    override suspend fun decodeVin(vin: String): VehicleSpec {
        failWith?.let { throw it }
        return specs[vin] ?: throw AppError.VinNotDecoded("unknown VIN")
    }

    override suspend fun makes(): List<Make> {
        failWith?.let { throw it }
        return makes
    }

    override suspend fun models(make: String, year: Int): List<String> {
        failWith?.let { throw it }
        return models[make to year].orEmpty()
    }
}

class FakeSettingsRepository(initial: UserSettings = UserSettings()) : SettingsRepository {
    override val settings = MutableStateFlow(initial)
    override suspend fun setTheme(theme: ThemePreference) = settings.update { it.copy(theme = theme) }
    override suspend fun setRecallChecks(enabled: Boolean) = settings.update { it.copy(recallChecks = enabled) }
    override suspend fun setWifiOnly(wifiOnly: Boolean) = settings.update { it.copy(wifiOnly = wifiOnly) }
}

class FakeRecallCheckScheduler : RecallCheckScheduler {
    /** null when cancelled; otherwise the wifiOnly flag of the last schedule. */
    var scheduledWifiOnly: Boolean? = null
        private set

    override fun schedule(wifiOnly: Boolean) {
        scheduledWifiOnly = wifiOnly
    }

    override fun cancel() {
        scheduledWifiOnly = null
    }

    var checkNowCount = 0
        private set

    override fun checkNow() {
        checkNowCount++
    }
}
