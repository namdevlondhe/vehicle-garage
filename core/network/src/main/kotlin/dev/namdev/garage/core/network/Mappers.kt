package dev.namdev.garage.core.network

import dev.namdev.garage.core.model.Make
import dev.namdev.garage.core.model.Recall
import dev.namdev.garage.core.model.VehicleSpec
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

/** vPIC could not tell what the VIN is; [reason] is its own explanation. */
class VinNotDecodedException(val reason: String) : Exception(reason)

private val absent = setOf("", "Not Applicable", "null", "0")

private fun String.orNull(): String? = trim().takeUnless { it in absent }

/** "MARYSVILLE" → "Marysville"; vPIC writes places in capitals. */
private fun String.titleCase(): String = lowercase(Locale.ROOT).split(' ').joinToString(" ") { word ->
    word.replaceFirstChar { it.titlecase(Locale.ROOT) }
}.replace("(usa)", "(USA)", ignoreCase = true)

/**
 * vPIC answers even for VINs it cannot read, with an error code. A make, model and year are what we need; when
 * they are missing, the error text says why. Minor errors (an unknown trim, say) still give a usable spec.
 */
fun DecodedVinDto.toSpec(): VehicleSpec {
    val year = modelYear.toIntOrNull()
    if (make.orNull() == null || model.orNull() == null || year == null) {
        throw VinNotDecodedException(errorReasons().ifBlank { "the VIN was not recognised" })
    }
    return VehicleSpec(
        vin = vin,
        make = make.trim(),
        model = model.trim(),
        year = year,
        trim = trim.orNull(),
        bodyClass = bodyClass.orNull(),
        fuelType = listOfNotNull(fuelType.orNull(), electrification.orNull()).joinToString(", ").ifEmpty { null },
        engine = engine(),
        transmission = listOfNotNull(
            transmissionSpeeds.orNull()?.let { "$it-speed" },
            transmissionStyle.orNull()?.lowercase(),
        ).joinToString(" ").ifEmpty { null },
        driveType = driveType.orNull(),
        plant = listOfNotNull(plantCity.orNull(), plantState.orNull(), plantCountry.orNull())
            .joinToString(", ") { it.titleCase() }.ifEmpty { null },
        manufacturer = manufacturer.orNull(),
    )
}

/** "1 - Check digit…; 7 - Manufacturer…" → "Check digit…; Manufacturer…" */
private fun DecodedVinDto.errorReasons(): String = errorText.split(';')
    .map { it.substringAfter(" - ").trim() }
    .filter { it.isNotEmpty() }
    .joinToString("; ")

/** "3.0 L V6, 240 hp" from displacement, layout, cylinder count and power, using whatever is present. */
private fun DecodedVinDto.engine(): String? {
    val litres = displacementL.toDoubleOrNull()?.let { String.format(Locale.ROOT, "%.1f L", it) }
    val layout = cylinders.orNull()?.let { count ->
        when {
            engineConfiguration.startsWith("V") -> "V$count"
            engineConfiguration.startsWith("In-Line") -> "I$count"
            else -> "$count-cylinder"
        }
    }
    val size = listOfNotNull(litres, layout).joinToString(" ").ifEmpty { null }
    return listOfNotNull(size, horsepower.orNull()?.let { "$it hp" }).joinToString(", ").ifEmpty { null }
}

private val recallDate = DateTimeFormatter.ofPattern("dd/MM/yyyy")

fun RecallDto.toRecall() = Recall(
    campaign = campaign.trim(),
    component = component.trim(),
    summary = summary.trim(),
    consequence = consequence.trim(),
    remedy = remedy.trim(),
    notes = notes.trim(),
    reportedOn = try {
        LocalDate.parse(reportReceivedDate.trim(), recallDate)
    } catch (_: DateTimeParseException) {
        null
    },
    parkIt = parkIt,
    parkOutside = parkOutside,
    overTheAir = overTheAir,
)

fun MakeDto.toMake() = Make(id, name.trim())
