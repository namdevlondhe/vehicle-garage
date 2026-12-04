package dev.namdev.garage.core.model

/** A car in the user's garage. [vin] and [spec] are present when it was added by VIN. */
data class Vehicle(
    val id: Long,
    val nickname: String,
    val make: String,
    val model: String,
    val year: Int,
    val vin: String? = null,
    val spec: VehicleSpec? = null,
    val addedAtMillis: Long = 0,
    /** When recalls were last fetched; null until the first successful check. */
    val recallsCheckedAtMillis: Long? = null,
) {
    val title: String get() = "$year $make $model"
}

/** What a VIN decodes to. Optional fields are null when the manufacturer did not report them. */
data class VehicleSpec(
    val vin: String,
    val make: String,
    val model: String,
    val year: Int,
    val trim: String? = null,
    val bodyClass: String? = null,
    val fuelType: String? = null,
    val engine: String? = null,
    val transmission: String? = null,
    val driveType: String? = null,
    val plant: String? = null,
    val manufacturer: String? = null,
)

/** A vehicle to save, before it has an ID. */
data class NewVehicle(
    val make: String,
    val model: String,
    val year: Int,
    val nickname: String = "",
    val spec: VehicleSpec? = null,
)

/** One row of the garage list. */
data class GarageItem(
    val vehicle: Vehicle,
    val openRecalls: Int,
    /** At least one open recall tells owners not to drive or to park outside. */
    val urgent: Boolean,
)

data class Make(val id: Int, val name: String)
