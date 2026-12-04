package dev.namdev.garage.core.testing

import dev.namdev.garage.core.model.Recall
import dev.namdev.garage.core.model.VehicleSpec
import java.time.LocalDate

object TestData {
    /** A real, correctly check-digited VIN (2003 Honda Accord EX-V6 coupe). */
    const val ACCORD_VIN = "1HGCM82633A004352"

    val accordSpec = VehicleSpec(
        vin = ACCORD_VIN,
        make = "HONDA",
        model = "Accord",
        year = 2003,
        trim = "EX-V6",
        bodyClass = "Coupe",
        fuelType = "Gasoline",
        engine = "3.0 L V6, 240 hp",
        transmission = "5-speed automatic",
        plant = "Marysville, Ohio, United States (USA)",
        manufacturer = "AMERICAN HONDA MOTOR CO., INC.",
    )

    fun recall(
        campaign: String,
        reportedOn: LocalDate? = LocalDate.of(2020, 1, 1),
        parkIt: Boolean = false,
        parkOutside: Boolean = false,
        acknowledged: Boolean = false,
    ) = Recall(
        campaign = campaign,
        component = "AIR BAGS",
        summary = "Summary of $campaign",
        consequence = "Consequence of $campaign",
        remedy = "Remedy of $campaign",
        reportedOn = reportedOn,
        parkIt = parkIt,
        parkOutside = parkOutside,
        acknowledged = acknowledged,
    )
}
