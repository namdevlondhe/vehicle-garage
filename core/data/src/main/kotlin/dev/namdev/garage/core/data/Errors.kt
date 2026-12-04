package dev.namdev.garage.core.data

import dev.namdev.garage.core.domain.AppError
import dev.namdev.garage.core.network.VinNotDecodedException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException

/** Translates transport failures into the domain's [AppError]s, so the UI never sees Retrofit or OkHttp types. */
internal suspend fun <T> remote(block: suspend () -> T): T = try {
    block()
} catch (e: CancellationException) {
    throw e
} catch (e: HttpException) {
    throw AppError.Server(e.code(), e)
} catch (e: VinNotDecodedException) {
    throw AppError.VinNotDecoded(e.reason, e)
} catch (e: SerializationException) {
    throw AppError.Unexpected(e)
} catch (e: IOException) {
    throw AppError.Offline(e)
}
