package dev.namdev.garage.core.model

import java.time.LocalDate

/** A safety recall campaign that covers a vehicle, as published by NHTSA. */
data class Recall(
    val campaign: String,
    val component: String,
    val summary: String,
    val consequence: String,
    val remedy: String,
    val notes: String = "",
    val reportedOn: LocalDate? = null,
    /** "Park it": do not drive until repaired. */
    val parkIt: Boolean = false,
    /** Park outside and away from buildings: fire risk. */
    val parkOutside: Boolean = false,
    val overTheAir: Boolean = false,
    /** The owner marked it as handled (repaired, or not applicable). Kept across refreshes. */
    val acknowledged: Boolean = false,
) {
    val urgent: Boolean get() = parkIt || parkOutside

    /** "AIR BAGS:FRONTAL:DRIVER SIDE" → "Air bags › Frontal › Driver side" */
    val title: String
        get() = component.split(':')
            .map { part -> part.trim().lowercase().replaceFirstChar { it.titlecase() } }
            .filter { it.isNotEmpty() }
            .joinToString(" › ")
            .ifEmpty { "Recall" }
}

data class VehicleDetail(val vehicle: Vehicle, val recalls: List<Recall>) {
    val openRecalls: List<Recall> get() = recalls.filterNot { it.acknowledged }
}
