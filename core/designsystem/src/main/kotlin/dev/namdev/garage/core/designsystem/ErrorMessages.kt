package dev.namdev.garage.core.designsystem

import android.content.res.Resources
import dev.namdev.garage.core.domain.AppError
import dev.namdev.garage.core.domain.VinCheck

/** Text for a failure, saying what happened and what to do. */
fun Resources.describe(error: Throwable): String = when (error) {
    is AppError.Offline -> getString(R.string.error_offline)
    is AppError.Server -> getString(R.string.error_server, error.code)
    is AppError.VinNotDecoded -> getString(R.string.error_vin_not_decoded, error.reason)
    is AppError.AlreadyInGarage -> getString(R.string.error_already_in_garage)
    is AppError.InvalidVin -> describe(error.check) ?: getString(R.string.error_unexpected)
    else -> getString(R.string.error_unexpected)
}

/** Why a VIN is invalid, or null when it is valid. */
fun Resources.describe(check: VinCheck): String? = when (check) {
    is VinCheck.Valid -> null
    is VinCheck.WrongLength -> getString(R.string.vin_wrong_length, check.length)
    is VinCheck.InvalidCharacters -> getString(
        R.string.vin_invalid_characters,
        check.characters.sorted().joinToString(", "),
    )
    is VinCheck.BadCheckDigit -> getString(R.string.vin_bad_check_digit, check.expected.toString())
}
