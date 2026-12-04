package dev.namdev.garage.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// NHTSA's JSON, field for field. Everything is optional: the vPIC API leaves out or blanks what it does not know.

@Serializable
data class VpicResponse<T>(
    @SerialName("Count") val count: Int = 0,
    @SerialName("Message") val message: String = "",
    @SerialName("Results") val results: List<T> = emptyList(),
)

@Serializable
data class DecodedVinDto(
    @SerialName("VIN") val vin: String = "",
    @SerialName("ErrorCode") val errorCode: String = "",
    @SerialName("ErrorText") val errorText: String = "",
    @SerialName("Make") val make: String = "",
    @SerialName("Model") val model: String = "",
    @SerialName("ModelYear") val modelYear: String = "",
    @SerialName("Trim") val trim: String = "",
    @SerialName("BodyClass") val bodyClass: String = "",
    @SerialName("FuelTypePrimary") val fuelType: String = "",
    @SerialName("ElectrificationLevel") val electrification: String = "",
    @SerialName("DisplacementL") val displacementL: String = "",
    @SerialName("EngineCylinders") val cylinders: String = "",
    @SerialName("EngineConfiguration") val engineConfiguration: String = "",
    @SerialName("EngineHP") val horsepower: String = "",
    @SerialName("TransmissionStyle") val transmissionStyle: String = "",
    @SerialName("TransmissionSpeeds") val transmissionSpeeds: String = "",
    @SerialName("DriveType") val driveType: String = "",
    @SerialName("PlantCity") val plantCity: String = "",
    @SerialName("PlantState") val plantState: String = "",
    @SerialName("PlantCountry") val plantCountry: String = "",
    @SerialName("Manufacturer") val manufacturer: String = "",
)

@Serializable
data class MakeDto(
    @SerialName("MakeId") val id: Int,
    @SerialName("MakeName") val name: String,
)

@Serializable
data class ModelDto(
    @SerialName("Model_ID") val id: Int = 0,
    @SerialName("Model_Name") val name: String,
)

@Serializable
data class RecallsResponse(
    @SerialName("Count") val count: Int = 0,
    @SerialName("Message") val message: String = "",
    val results: List<RecallDto> = emptyList(),
)

@Serializable
data class RecallDto(
    @SerialName("NHTSACampaignNumber") val campaign: String,
    @SerialName("Component") val component: String = "",
    @SerialName("Summary") val summary: String = "",
    @SerialName("Consequence") val consequence: String = "",
    @SerialName("Remedy") val remedy: String = "",
    @SerialName("Notes") val notes: String = "",
    @SerialName("ReportReceivedDate") val reportReceivedDate: String = "",
    @SerialName("parkIt") val parkIt: Boolean = false,
    @SerialName("parkOutSide") val parkOutside: Boolean = false,
    @SerialName("overTheAirUpdate") val overTheAir: Boolean = false,
)
