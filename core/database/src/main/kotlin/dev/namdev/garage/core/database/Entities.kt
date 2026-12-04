package dev.namdev.garage.core.database

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "vehicles", indices = [Index(value = ["vin"], unique = true)])
data class VehicleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nickname: String,
    val make: String,
    val model: String,
    val year: Int,
    val vin: String? = null,
    val trim: String? = null,
    @ColumnInfo(name = "body_class") val bodyClass: String? = null,
    @ColumnInfo(name = "fuel_type") val fuelType: String? = null,
    val engine: String? = null,
    val transmission: String? = null,
    @ColumnInfo(name = "drive_type") val driveType: String? = null,
    val plant: String? = null,
    val manufacturer: String? = null,
    @ColumnInfo(name = "added_at") val addedAt: Long,
    @ColumnInfo(name = "recalls_checked_at") val recallsCheckedAt: Long? = null,
)

/** One recall campaign for one vehicle. Deleted with the vehicle. */
@Entity(
    tableName = "recalls",
    primaryKeys = ["vehicle_id", "campaign"],
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicle_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class RecallEntity(
    @ColumnInfo(name = "vehicle_id") val vehicleId: Long,
    val campaign: String,
    val component: String,
    val summary: String,
    val consequence: String,
    val remedy: String,
    val notes: String,
    /** Epoch day; null when NHTSA gave no date. */
    @ColumnInfo(name = "reported_on") val reportedOn: Long?,
    @ColumnInfo(name = "park_it") val parkIt: Boolean,
    @ColumnInfo(name = "park_outside") val parkOutside: Boolean,
    @ColumnInfo(name = "over_the_air") val overTheAir: Boolean,
    val acknowledged: Boolean = false,
)

/** Car makes, cached so browsing works offline after the first visit. */
@Entity(tableName = "makes")
data class MakeEntity(@PrimaryKey val id: Int, val name: String)

/** A garage row: the vehicle with counts computed by SQL. */
data class GarageRow(
    @Embedded val vehicle: VehicleEntity,
    @ColumnInfo(name = "open_recalls") val openRecalls: Int,
    @ColumnInfo(name = "urgent_recalls") val urgentRecalls: Int,
)
