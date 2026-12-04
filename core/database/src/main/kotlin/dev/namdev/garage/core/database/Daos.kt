package dev.namdev.garage.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {
    @Query(
        """
        SELECT v.*,
            COUNT(r.campaign) AS open_recalls,
            COALESCE(SUM(r.park_it OR r.park_outside), 0) AS urgent_recalls
        FROM vehicles v
        LEFT JOIN recalls r ON r.vehicle_id = v.id AND r.acknowledged = 0
        GROUP BY v.id
        """,
    )
    fun observeGarage(): Flow<List<GarageRow>>

    @Query("SELECT * FROM vehicles WHERE id = :id")
    fun observe(id: Long): Flow<VehicleEntity?>

    @Query("SELECT * FROM vehicles WHERE id = :id")
    suspend fun get(id: Long): VehicleEntity?

    @Query("SELECT * FROM vehicles ORDER BY id")
    suspend fun all(): List<VehicleEntity>

    @Query("SELECT * FROM vehicles WHERE vin = :vin")
    suspend fun findByVin(vin: String): VehicleEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(vehicle: VehicleEntity): Long

    @Query("UPDATE vehicles SET nickname = :nickname WHERE id = :id")
    suspend fun rename(id: Long, nickname: String)

    @Query("UPDATE vehicles SET recalls_checked_at = :at WHERE id = :id")
    suspend fun markRecallsChecked(id: Long, at: Long)

    @Query("DELETE FROM vehicles WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface RecallDao {
    @Query("SELECT * FROM recalls WHERE vehicle_id = :vehicleId")
    fun observe(vehicleId: Long): Flow<List<RecallEntity>>

    @Query("SELECT * FROM recalls WHERE vehicle_id = :vehicleId")
    suspend fun forVehicle(vehicleId: Long): List<RecallEntity>

    @Query("DELETE FROM recalls WHERE vehicle_id = :vehicleId")
    suspend fun deleteForVehicle(vehicleId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(recalls: List<RecallEntity>)

    /** Swaps a vehicle's recalls for a fresh download in one transaction, so readers never see a half list. */
    @Transaction
    suspend fun replace(vehicleId: Long, recalls: List<RecallEntity>) {
        deleteForVehicle(vehicleId)
        insertAll(recalls)
    }

    @Query("UPDATE recalls SET acknowledged = :acknowledged WHERE vehicle_id = :vehicleId AND campaign = :campaign")
    suspend fun setAcknowledged(vehicleId: Long, campaign: String, acknowledged: Boolean)
}

@Dao
interface MakeDao {
    @Query("SELECT * FROM makes ORDER BY name")
    suspend fun all(): List<MakeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(makes: List<MakeEntity>)
}
