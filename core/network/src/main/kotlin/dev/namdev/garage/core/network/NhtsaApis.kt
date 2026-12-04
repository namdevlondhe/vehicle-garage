package dev.namdev.garage.core.network

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/** vPIC, NHTSA's product information catalogue: https://vpic.nhtsa.dot.gov/api/ */
interface VpicApi {
    @GET("DecodeVinValues/{vin}?format=json")
    suspend fun decodeVin(@Path("vin") vin: String): VpicResponse<DecodedVinDto>

    @GET("GetMakesForVehicleType/car?format=json")
    suspend fun carMakes(): VpicResponse<MakeDto>

    @GET("GetModelsForMakeYear/make/{make}/modelyear/{year}?format=json")
    suspend fun models(@Path("make") make: String, @Path("year") year: Int): VpicResponse<ModelDto>
}

/** NHTSA recalls: https://www.nhtsa.gov/nhtsa-datasets-and-apis#recalls */
interface RecallsApi {
    @GET("recalls/recallsByVehicle")
    suspend fun recallsByVehicle(
        @Query("make") make: String,
        @Query("model") model: String,
        @Query("modelYear") year: Int,
    ): Response<RecallsResponse>
}
