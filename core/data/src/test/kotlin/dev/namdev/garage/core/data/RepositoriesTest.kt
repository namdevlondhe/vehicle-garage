package dev.namdev.garage.core.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import dev.namdev.garage.core.database.GarageDatabase
import dev.namdev.garage.core.domain.AppError
import dev.namdev.garage.core.model.Make
import dev.namdev.garage.core.model.NewVehicle
import dev.namdev.garage.core.model.Recall
import dev.namdev.garage.core.model.VehicleSpec
import dev.namdev.garage.core.network.NhtsaDataSource
import dev.namdev.garage.core.network.VinNotDecodedException
import dev.namdev.garage.core.testing.TestData
import dev.namdev.garage.core.testing.TestData.recall
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RepositoriesTest {
    private val db = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        GarageDatabase::class.java,
    )
        .allowMainThreadQueries()
        .build()
    private val clock = Clock.fixed(Instant.parse("2026-12-04T10:00:00Z"), ZoneOffset.UTC)
    private val network = FakeNetwork()
    private val vehicles = OfflineFirstVehicleRepository(db.vehicleDao(), clock)
    private val recalls = OfflineFirstRecallRepository(db.vehicleDao(), db.recallDao(), network, clock)
    private val catalog = CachedCatalogRepository(db.makeDao(), network)

    @After
    fun close() = db.close()

    @Test
    fun `a vehicle round-trips with its spec`() = runTest {
        val id = vehicles.add(NewVehicle("HONDA", "Accord", 2003, "Daily", TestData.accordSpec))
        val stored = vehicles.observeVehicle(id).first()!!

        assertEquals(TestData.accordSpec, stored.spec)
        assertEquals(clock.millis(), stored.addedAtMillis)
        assertEquals(id, vehicles.findByVin(TestData.ACCORD_VIN)?.id)
    }

    @Test
    fun `refresh keeps acknowledgements and reports news only after the first check`() = runTest {
        val id = vehicles.add(NewVehicle("HONDA", "Accord", 2003, "Daily"))
        network.recalls = listOf(recall("A"), recall("B"))

        assertTrue(recalls.refresh(id).isEmpty())
        recalls.acknowledge(id, "A", true)
        network.recalls = listOf(recall("A"), recall("B"), recall("C", parkIt = true))
        assertEquals(listOf("C"), recalls.refresh(id).map { it.campaign })

        val stored = recalls.observeRecalls(id).first().associateBy { it.campaign }
        assertTrue(stored.getValue("A").acknowledged)
        val garage = vehicles.observeGarage().first().single()
        assertEquals(2, garage.openRecalls)
        assertTrue(garage.urgent)
        assertEquals(clock.millis(), garage.vehicle.recallsCheckedAtMillis)
    }

    @Test
    fun `network failures become domain errors`() = runTest {
        val id = vehicles.add(NewVehicle("HONDA", "Accord", 2003, "Daily"))
        network.error = IOException("no route")
        expect<AppError.Offline> { recalls.refresh(id) }
        network.error = HttpException(Response.error<Any>(503, "".toResponseBody()))
        expect<AppError.Server> { recalls.refresh(id) }
        network.error = VinNotDecodedException("Check digit wrong")
        expect<AppError.VinNotDecoded> { catalog.decodeVin(TestData.ACCORD_VIN) }
    }

    @Test
    fun `makes are downloaded once and then read from the database`() = runTest {
        assertEquals(2, catalog.makes().size)
        network.error = IOException("offline now")
        assertEquals(listOf("FORD", "HONDA"), catalog.makes().map { it.name })
        assertEquals(1, network.makeCalls)
    }

    private suspend inline fun <reified T : AppError> expect(block: () -> Unit) {
        try {
            block()
            fail("expected ${T::class.simpleName}")
        } catch (e: AppError) {
            assertTrue("got $e", e is T)
        }
    }

    private class FakeNetwork : NhtsaDataSource {
        var recalls: List<Recall> = emptyList()
        var error: Exception? = null
        var makeCalls = 0

        override suspend fun decodeVin(vin: String): VehicleSpec = error?.let { throw it } ?: TestData.accordSpec
        override suspend fun carMakes(): List<Make> {
            error?.let { throw it }
            makeCalls++
            return listOf(Make(474, "HONDA"), Make(460, "FORD"))
        }
        override suspend fun models(make: String, year: Int): List<String> = emptyList()
        override suspend fun recalls(make: String, model: String, year: Int): List<Recall> =
            error?.let { throw it } ?: recalls
    }
}
