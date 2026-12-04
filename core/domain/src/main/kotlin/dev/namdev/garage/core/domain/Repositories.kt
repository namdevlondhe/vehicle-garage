package dev.namdev.garage.core.domain

import dev.namdev.garage.core.model.GarageItem
import dev.namdev.garage.core.model.Make
import dev.namdev.garage.core.model.NewVehicle
import dev.namdev.garage.core.model.Recall
import dev.namdev.garage.core.model.ThemePreference
import dev.namdev.garage.core.model.UserSettings
import dev.namdev.garage.core.model.Vehicle
import dev.namdev.garage.core.model.VehicleSpec
import kotlinx.coroutines.flow.Flow

// Ports of the domain layer. core:data implements them; features see only these interfaces and the use cases.

interface VehicleRepository {
    fun observeGarage(): Flow<List<GarageItem>>
    fun observeVehicle(id: Long): Flow<Vehicle?>
    suspend fun vehicles(): List<Vehicle>
    suspend fun findByVin(vin: String): Vehicle?
    suspend fun add(vehicle: NewVehicle): Long
    suspend fun rename(id: Long, nickname: String)
    suspend fun remove(id: Long)
}

interface RecallRepository {
    fun observeRecalls(vehicleId: Long): Flow<List<Recall>>

    /**
     * Fetches the vehicle's recalls and stores them, keeping what the owner acknowledged.
     * Returns the campaigns that were not known before; empty on the first check of a vehicle.
     */
    suspend fun refresh(vehicleId: Long): List<Recall>

    suspend fun acknowledge(vehicleId: Long, campaign: String, acknowledged: Boolean)
}

/** NHTSA's vehicle catalogue: VIN decoding, makes and models. */
interface CatalogRepository {
    suspend fun decodeVin(vin: String): VehicleSpec
    suspend fun makes(): List<Make>
    suspend fun models(make: String, year: Int): List<String>
}

interface SettingsRepository {
    val settings: Flow<UserSettings>
    suspend fun setTheme(theme: ThemePreference)
    suspend fun setRecallChecks(enabled: Boolean)
    suspend fun setWifiOnly(wifiOnly: Boolean)
}

/** Schedules the periodic background recall check. Implemented with WorkManager in core:sync. */
interface RecallCheckScheduler {
    fun schedule(wifiOnly: Boolean)
    fun cancel()

    /** Runs the same check once, as soon as there is a connection. */
    fun checkNow()
}
