package dev.namdev.garage.core.domain

/** Failures the UI explains to the user. Repositories translate transport and storage errors into these. */
sealed class AppError(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class Offline(cause: Throwable? = null) : AppError("No connection", cause)
    class Server(val code: Int, cause: Throwable? = null) : AppError("Server error $code", cause)
    class VinNotDecoded(val reason: String, cause: Throwable? = null) : AppError("VIN not decoded: $reason", cause)
    class InvalidVin(val check: VinCheck) : AppError("Invalid VIN: $check")
    class AlreadyInGarage(val vehicleId: Long) : AppError("Already in the garage")
    class Unexpected(cause: Throwable) : AppError(cause.message ?: "Unexpected error", cause)
}

/** Runs [block], turning anything but cancellation into a failed Result holding an [AppError]. */
inline fun <T> appResult(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (e: kotlinx.coroutines.CancellationException) {
    throw e
} catch (e: AppError) {
    Result.failure(e)
} catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
    Result.failure(AppError.Unexpected(e))
}
