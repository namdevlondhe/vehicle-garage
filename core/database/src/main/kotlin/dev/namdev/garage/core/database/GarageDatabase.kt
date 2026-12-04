package dev.namdev.garage.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [VehicleEntity::class, RecallEntity::class, MakeEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class GarageDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
    abstract fun recallDao(): RecallDao
    abstract fun makeDao(): MakeDao
}
