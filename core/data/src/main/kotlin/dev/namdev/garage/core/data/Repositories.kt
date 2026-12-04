package dev.namdev.garage.core.data

import dev.namdev.garage.core.database.MakeDao
import dev.namdev.garage.core.database.RecallDao
import dev.namdev.garage.core.database.VehicleDao
import dev.namdev.garage.core.domain.CatalogRepository
import dev.namdev.garage.core.domain.RecallRepository
import dev.namdev.garage.core.domain.VehicleRepository
import dev.namdev.garage.core.model.GarageItem
import dev.namdev.garage.core.model.Make
import dev.namdev.garage.core.model.NewVehicle
import dev.namdev.garage.core.model.Recall
import dev.namdev.garage.core.model.Vehicle
import dev.namdev.garage.core.model.VehicleSpec
import dev.namdev.garage.core.network.NhtsaDataSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

/** The database is the source of truth; screens observe it, and network results are written into it. */
class OfflineFirstVehicleRepository @Inject constructor(
    private val dao: VehicleDao,
    private val clock: Clock,
) : VehicleRepository {
    override fun observeGarage(): Flow<List<GarageItem>> = dao.observeGarage().map { rows -> rows.map { it.toModel() } }
    override fun observeVehicle(id: Long): Flow<Vehicle?> = dao.observe(id).map { it?.toModel() }
    override suspend fun vehicles(): List<Vehicle> = dao.all().map { it.toModel() }
    override suspend fun findByVin(vin: String): Vehicle? = dao.findByVin(vin)?.toModel()
    override suspend fun add(vehicle: NewVehicle): Long = dao.insert(vehicle.toEntity(clock.millis()))
    override suspend fun rename(id: Long, nickname: String) = dao.rename(id, nickname)
    override suspend fun remove(id: Long) = dao.delete(id)
}

class OfflineFirstRecallRepository @Inject constructor(
    private val vehicles: VehicleDao,
    private val recalls: RecallDao,
    private val network: NhtsaDataSource,
    private val clock: Clock,
) : RecallRepository {

    override fun observeRecalls(vehicleId: Long): Flow<List<Recall>> =
        recalls.observe(vehicleId).map { list -> list.map { it.toModel() } }

    override suspend fun refresh(vehicleId: Long): List<Recall> {
        val vehicle = vehicles.get(vehicleId) ?: return emptyList()
        val fresh = remote { network.recalls(vehicle.make, vehicle.model, vehicle.year) }
        val before = recalls.forVehicle(vehicleId)
        val acknowledged = before.filter { it.acknowledged }.map { it.campaign }.toSet()
        val known = before.map { it.campaign }.toSet()
        recalls.replace(
            vehicleId,
            fresh.map { it.copy(acknowledged = it.campaign in acknowledged).toEntity(vehicleId) },
        )
        vehicles.markRecallsChecked(vehicleId, clock.millis())
        // On the first check everything is "new"; only later checks have news worth a notification.
        return if (vehicle.recallsCheckedAt == null) emptyList() else fresh.filter { it.campaign !in known }
    }

    override suspend fun acknowledge(vehicleId: Long, campaign: String, acknowledged: Boolean) =
        recalls.setAcknowledged(vehicleId, campaign, acknowledged)
}

/** Makes are cached in the database after the first download; VINs and models always come from the network. */
@Singleton
class CachedCatalogRepository @Inject constructor(
    private val makes: MakeDao,
    private val network: NhtsaDataSource,
) : CatalogRepository {
    override suspend fun decodeVin(vin: String): VehicleSpec = remote { network.decodeVin(vin) }

    override suspend fun makes(): List<Make> {
        val cached = makes.all()
        if (cached.isNotEmpty()) return cached.map { it.toModel() }
        val fresh = remote { network.carMakes() }
        makes.insertAll(fresh.map { it.toEntity() })
        return fresh
    }

    override suspend fun models(make: String, year: Int): List<String> = remote { network.models(make, year) }
}
