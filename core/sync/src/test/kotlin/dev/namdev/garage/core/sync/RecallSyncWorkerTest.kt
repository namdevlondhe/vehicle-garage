package dev.namdev.garage.core.sync

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import dev.namdev.garage.core.domain.AppError
import dev.namdev.garage.core.domain.CheckAllRecallsUseCase
import dev.namdev.garage.core.model.NewVehicle
import dev.namdev.garage.core.model.Recall
import dev.namdev.garage.core.model.Vehicle
import dev.namdev.garage.core.testing.FakeRecallRepository
import dev.namdev.garage.core.testing.FakeVehicleRepository
import dev.namdev.garage.core.testing.TestData.recall
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RecallSyncWorkerTest {
    private val recalls = FakeRecallRepository()
    private val vehicles = FakeVehicleRepository(recalls)
    private val notified = mutableListOf<Pair<String, List<String>>>()
    private val notifier = object : RecallNotifier {
        override fun notifyNewRecalls(vehicle: Vehicle, recalls: List<Recall>) {
            notified += vehicle.nickname to recalls.map { it.campaign }
        }
    }

    private fun worker(attempt: Int = 0) = TestListenableWorkerBuilder<RecallSyncWorker>(
        ApplicationProvider.getApplicationContext(),
    ).setRunAttemptCount(attempt).setWorkerFactory(object : WorkerFactory() {
        override fun createWorker(context: Context, name: String, params: WorkerParameters): ListenableWorker =
            RecallSyncWorker(context, params, CheckAllRecallsUseCase(vehicles, recalls), notifier)
    }).build()

    @Test
    fun `notifies once per vehicle with new recalls`() = runTest {
        val id = vehicles.add(NewVehicle("HONDA", "Accord", 2003, "Daily"))
        recalls.published[id] = listOf(recall("A"))
        assertEquals(ListenableWorker.Result.success(), worker().doWork())
        assertEquals(emptyList<Any>(), notified)

        recalls.published[id] = listOf(recall("A"), recall("B"), recall("C"))
        assertEquals(ListenableWorker.Result.success(), worker().doWork())
        assertEquals(listOf("Daily" to listOf("B", "C")), notified)
    }

    @Test
    fun `retries a few times when every check failed`() = runTest {
        vehicles.add(NewVehicle("HONDA", "Accord", 2003, "Daily"))
        recalls.failWith = AppError.Offline()
        assertEquals(ListenableWorker.Result.retry(), worker(attempt = 0).doWork())
        assertEquals(ListenableWorker.Result.success(), worker(attempt = 3).doWork())
    }

    @Test
    fun `wifi-only checks wait for an unmetered network`() {
        assertEquals(NetworkType.UNMETERED, WorkManagerRecallCheckScheduler.constraints(true).requiredNetworkType)
        assertEquals(NetworkType.CONNECTED, WorkManagerRecallCheckScheduler.constraints(false).requiredNetworkType)
    }
}
