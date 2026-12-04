package dev.namdev.garage.core.network

import kotlinx.serialization.json.Json

/** NHTSA adds fields from time to time; unknown ones are ignored rather than failing the parse. */
val NhtsaJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    explicitNulls = false
}
