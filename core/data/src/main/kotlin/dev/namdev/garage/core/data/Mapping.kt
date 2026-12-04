package dev.namdev.garage.core.data

import dev.namdev.garage.core.database.GarageRow
import dev.namdev.garage.core.database.MakeEntity
import dev.namdev.garage.core.database.RecallEntity
import dev.namdev.garage.core.database.VehicleEntity
import dev.namdev.garage.core.model.GarageItem
import dev.namdev.garage.core.model.Make
import dev.namdev.garage.core.model.NewVehicle
import dev.namdev.garage.core.model.Recall
import dev.namdev.garage.core.model.Vehicle
import dev.namdev.garage.core.model.VehicleSpec
import java.time.LocalDate

internal fun VehicleEntity.toModel() = Vehicle(
    id = id,
    nickname = nickname,
    make = make,
    model = model,
    year = year,
    vin = vin,
    spec = vin?.let {
        VehicleSpec(
            it,
            make,
            model,
            year,
            trim,
            bodyClass,
            fuelType,
            engine,
            transmission,
            driveType,
            plant,
            manufacturer,
        )
    },
    addedAtMillis = addedAt,
    recallsCheckedAtMillis = recallsCheckedAt,
)

internal fun NewVehicle.toEntity(now: Long) = VehicleEntity(
    nickname = nickname,
    make = make,
    model = model,
    year = year,
    vin = spec?.vin,
    trim = spec?.trim,
    bodyClass = spec?.bodyClass,
    fuelType = spec?.fuelType,
    engine = spec?.engine,
    transmission = spec?.transmission,
    driveType = spec?.driveType,
    plant = spec?.plant,
    manufacturer = spec?.manufacturer,
    addedAt = now,
)

internal fun GarageRow.toModel() = GarageItem(vehicle.toModel(), openRecalls, urgentRecalls > 0)

internal fun RecallEntity.toModel() = Recall(
    campaign = campaign,
    component = component,
    summary = summary,
    consequence = consequence,
    remedy = remedy,
    notes = notes,
    reportedOn = reportedOn?.let(LocalDate::ofEpochDay),
    parkIt = parkIt,
    parkOutside = parkOutside,
    overTheAir = overTheAir,
    acknowledged = acknowledged,
)

internal fun Recall.toEntity(vehicleId: Long) = RecallEntity(
    vehicleId = vehicleId,
    campaign = campaign,
    component = component,
    summary = summary,
    consequence = consequence,
    remedy = remedy,
    notes = notes,
    reportedOn = reportedOn?.toEpochDay(),
    parkIt = parkIt,
    parkOutside = parkOutside,
    overTheAir = overTheAir,
    acknowledged = acknowledged,
)

internal fun MakeEntity.toModel() = Make(id, name)
internal fun Make.toEntity() = MakeEntity(id, name)
