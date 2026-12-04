package dev.namdev.garage.core.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.namdev.garage.core.domain.RecallCheckScheduler
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class WorkManagerRecallCheckScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) : RecallCheckScheduler {

    override fun schedule(wifiOnly: Boolean) {
        val request = PeriodicWorkRequestBuilder<RecallSyncWorker>(INTERVAL_HOURS, TimeUnit.HOURS)
            .setConstraints(constraints(wifiOnly))
            .build()
        // UPDATE keeps the existing schedule's timing and only swaps the constraints.
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(RecallSyncWorker.UNIQUE_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    override fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(RecallSyncWorker.UNIQUE_NAME)
    }

    override fun checkNow() {
        val request = OneTimeWorkRequestBuilder<RecallSyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(RecallSyncWorker.UNIQUE_NAME_NOW, ExistingWorkPolicy.KEEP, request)
    }

    companion object {
        const val INTERVAL_HOURS = 12L

        fun constraints(wifiOnly: Boolean): Constraints = Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()
    }
}

@Module
@InstallIn(SingletonComponent::class)
internal abstract class SyncModule {
    @Binds
    abstract fun scheduler(impl: WorkManagerRecallCheckScheduler): RecallCheckScheduler

    @Binds
    abstract fun notifier(impl: AndroidRecallNotifier): RecallNotifier
}
