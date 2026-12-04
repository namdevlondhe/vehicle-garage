package dev.namdev.garage.core.network

import dev.namdev.garage.core.model.Make
import dev.namdev.garage.core.model.Recall
import dev.namdev.garage.core.model.VehicleSpec
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonObject
import retrofit2.HttpException
import retrofit2.Response
import javax.inject.Inject

/** Everything the app downloads, already mapped to the model. Transport errors pass through to core:data. */
interface NhtsaDataSource {
    suspend fun decodeVin(vin: String): VehicleSpec
    suspend fun carMakes(): List<Make>
    suspend fun models(make: String, year: Int): List<String>
    suspend fun recalls(make: String, model: String, year: Int): List<Recall>
}

class RetrofitNhtsaDataSource @Inject constructor(
    private val vpic: VpicApi,
    private val recallsApi: RecallsApi,
) : NhtsaDataSource {

    override suspend fun decodeVin(vin: String): VehicleSpec =
        vpic.decodeVin(vin).results.firstOrNull()?.toSpec()
            ?: throw VinNotDecodedException("the decoder returned nothing")

    override suspend fun carMakes(): List<Make> = vpic.carMakes().results.map { it.toMake() }.distinctBy { it.id }

    override suspend fun models(make: String, year: Int): List<String> =
        vpic.models(make, year).results.map { it.name.trim() }.distinct()

    override suspend fun recalls(make: String, model: String, year: Int): List<Recall> {
        val response = recallsApi.recallsByVehicle(make, model, year)
        val body = response.body() ?: emptyRecallsOrNull(response) ?: throw HttpException(response)
        return body.results.map { it.toRecall() }.distinctBy { it.campaign }
    }

    /**
     * The recalls API answers HTTP 400 when a vehicle simply has no recalls, with a normal body:
     * {"Count":0,"Message":"Results returned successfully","results":[]}. That is an answer, not an error.
     */
    private fun emptyRecallsOrNull(response: Response<RecallsResponse>): RecallsResponse? {
        val text = response.errorBody()?.string().takeIf { response.code() == HTTP_BAD_REQUEST }
        val results = text?.let { runCatching { NhtsaJson.parseToJsonElement(it).jsonObject["results"] }.getOrNull() }
        return if (results is JsonArray && results.isEmpty()) RecallsResponse() else null
    }

    private companion object {
        const val HTTP_BAD_REQUEST = 400
    }
}
