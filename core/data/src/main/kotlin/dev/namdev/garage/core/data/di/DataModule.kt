package dev.namdev.garage.core.data.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.namdev.garage.core.data.CachedCatalogRepository
import dev.namdev.garage.core.data.OfflineFirstRecallRepository
import dev.namdev.garage.core.data.OfflineFirstVehicleRepository
import dev.namdev.garage.core.domain.CatalogRepository
import dev.namdev.garage.core.domain.RecallRepository
import dev.namdev.garage.core.domain.VehicleRepository
import java.time.Clock

@Module
@InstallIn(SingletonComponent::class)
internal abstract class DataModule {
    @Binds
    abstract fun vehicles(impl: OfflineFirstVehicleRepository): VehicleRepository

    @Binds
    abstract fun recalls(impl: OfflineFirstRecallRepository): RecallRepository

    @Binds
    abstract fun catalog(impl: CachedCatalogRepository): CatalogRepository

    companion object {
        @Provides
        fun clock(): Clock = Clock.systemUTC()
    }
}
