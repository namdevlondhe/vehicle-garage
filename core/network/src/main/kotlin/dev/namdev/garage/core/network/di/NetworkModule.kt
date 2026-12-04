package dev.namdev.garage.core.network.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.namdev.garage.core.network.BuildConfig
import dev.namdev.garage.core.network.NhtsaDataSource
import dev.namdev.garage.core.network.RecallsApi
import dev.namdev.garage.core.network.RetrofitNhtsaDataSource
import dev.namdev.garage.core.network.VpicApi
import dev.namdev.garage.core.network.NhtsaJson
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class NetworkModule {

    @Binds
    abstract fun bindDataSource(impl: RetrofitNhtsaDataSource): NhtsaDataSource

    companion object {
        private const val TIMEOUT_SECONDS = 20L

        @Provides
        @Singleton
        fun okHttp(): OkHttpClient = OkHttpClient.Builder()
            .callTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .apply {
                if (BuildConfig.DEBUG) {
                    addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC))
                }
            }
            .build()

        fun retrofit(baseUrl: String, client: OkHttpClient): Retrofit = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(NhtsaJson.asConverterFactory("application/json".toMediaType()))
            .build()

        @Provides
        @Singleton
        fun vpicApi(client: OkHttpClient): VpicApi = retrofit(BuildConfig.VPIC_URL, client).create(VpicApi::class.java)

        @Provides
        @Singleton
        fun recallsApi(client: OkHttpClient): RecallsApi =
            retrofit(BuildConfig.RECALLS_URL, client).create(RecallsApi::class.java)
    }
}
