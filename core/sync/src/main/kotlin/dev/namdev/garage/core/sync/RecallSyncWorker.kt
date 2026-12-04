package dev.namdev.garage.core.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dev.namdev.garage.core.domain.CheckAllRecallsUseCase

/**
 * Periodic recall check. Every vehicle is refreshed; new campaigns raise one notification per vehicle.
 * A vehicle whose check failed (offline, server down) is retried at the next run, not with backoff, since
 * WorkManager already waits for a connection before starting.
 */
@HiltWorker
class RecallSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val checkAllRecalls: CheckAllRecallsUseCase,
    private val notifier: RecallNotifier,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val report = checkAllRecalls()
        report.newRecalls.forEach { (vehicle, recalls) -> notifier.notifyNewRecalls(vehicle, recalls) }
        return if (report.failed.isNotEmpty() && report.newRecalls.isEmpty() && runAttemptCount < MAX_RETRIES) {
            Result.retry()
        } else {
            Result.success()
        }
    }

    companion object {
        const val UNIQUE_NAME = "recall-check"
        const val UNIQUE_NAME_NOW = "recall-check-now"
        private const val MAX_RETRIES = 3
    }
}
