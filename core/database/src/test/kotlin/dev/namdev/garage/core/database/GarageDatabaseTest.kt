package dev.namdev.garage.core.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GarageDatabaseTest {
    private val db = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        GarageDatabase::class.java,
    )
        .allowMainThreadQueries()
        .build()
    private val vehicles = db.vehicleDao()
    private val recalls = db.recallDao()

    @After
    fun close() = db.close()

    private fun recall(vehicleId: Long, campaign: String, parkIt: Boolean = false, acknowledged: Boolean = false) =
        RecallEntity(vehicleId, campaign, "C", "S", "Q", "R", "", 18_000, parkIt, false, false, acknowledged)

    @Test
    fun `garage counts open and urgent recalls per vehicle`() = runTest {
        val a = vehicles.insert(
            VehicleEntity(nickname = "A", make = "HONDA", model = "Accord", year = 2003, addedAt = 1),
        )
        val b = vehicles.insert(VehicleEntity(nickname = "B", make = "FORD", model = "Focus", year = 2015, addedAt = 2))
        recalls.insertAll(
            listOf(recall(a, "1", parkIt = true), recall(a, "2"), recall(a, "3", acknowledged = true)),
        )

        val rows = vehicles.observeGarage().first().associateBy { it.vehicle.nickname }
        assertEquals(2, rows.getValue("A").openRecalls)
        assertEquals(1, rows.getValue("A").urgentRecalls)
        assertEquals(0, rows.getValue("B").openRecalls)
        assertEquals(b, rows.getValue("B").vehicle.id)
    }

    @Test
    fun `replacing recalls swaps the whole list and deleting a vehicle removes its recalls`() = runTest {
        val id = vehicles.insert(
            VehicleEntity(nickname = "A", make = "HONDA", model = "Accord", year = 2003, addedAt = 1),
        )
        recalls.insertAll(listOf(recall(id, "OLD")))
        recalls.replace(id, listOf(recall(id, "NEW1"), recall(id, "NEW2")))
        assertEquals(setOf("NEW1", "NEW2"), recalls.forVehicle(id).map { it.campaign }.toSet())

        vehicles.delete(id)
        assertTrue(recalls.forVehicle(id).isEmpty())
    }

    @Test(expected = android.database.sqlite.SQLiteConstraintException::class)
    fun `a VIN can be stored only once`() = runTest {
        val vin = "1HGCM82633A004352"
        vehicles.insert(VehicleEntity(nickname = "A", make = "H", model = "A", year = 2003, vin = vin, addedAt = 1))
        vehicles.insert(VehicleEntity(nickname = "B", make = "H", model = "A", year = 2003, vin = vin, addedAt = 2))
    }
}
