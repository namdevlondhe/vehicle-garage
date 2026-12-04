package dev.namdev.garage.core.database.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.namdev.garage.core.database.GarageDatabase
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object DatabaseModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): GarageDatabase =
        Room.databaseBuilder(context, GarageDatabase::class.java, "garage.db").build()

    @Provides
    fun vehicleDao(db: GarageDatabase) = db.vehicleDao()

    @Provides
    fun recallDao(db: GarageDatabase) = db.recallDao()

    @Provides
    fun makeDao(db: GarageDatabase) = db.makeDao()
}
