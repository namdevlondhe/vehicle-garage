package dev.namdev.garage.core.domain

import app.cash.turbine.test
import dev.namdev.garage.core.model.NewVehicle
import dev.namdev.garage.core.model.ThemePreference
import dev.namdev.garage.core.testing.FakeCatalogRepository
import dev.namdev.garage.core.testing.FakeRecallCheckScheduler
import dev.namdev.garage.core.testing.FakeRecallRepository
import dev.namdev.garage.core.testing.FakeSettingsRepository
import dev.namdev.garage.core.testing.FakeVehicleRepository
import dev.namdev.garage.core.testing.TestData
import dev.namdev.garage.core.testing.TestData.recall
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.time.LocalDate

class UseCasesTest {
    private val recalls = FakeRecallRepository()
    private val vehicles = FakeVehicleRepository(recalls)
    private val catalog = FakeCatalogRepository()
    private val add = AddVehicleUseCase(vehicles, recalls)

    @Test
    fun `decode validates locally before calling the catalogue`() = runTest {
        catalog.failWith = IllegalStateException("must not be called")
        val result = DecodeVinUseCase(catalog, vehicles)("1HGCM82633A004353")

        val error = result.exceptionOrNull() as AppError.InvalidVin
        assertEquals(VinCheck.BadCheckDigit('5', '3'), error.check)
    }

    @Test
    fun `decode returns the spec, and refuses a VIN already in the garage`() = runTest {
        val decode = DecodeVinUseCase(catalog, vehicles)
        assertEquals(TestData.accordSpec, decode("1hgcm82633a004352").getOrThrow())

        val id = add(NewVehicle("HONDA", "Accord", 2003, spec = TestData.accordSpec)).getOrThrow()
        val again = decode(TestData.ACCORD_VIN).exceptionOrNull()
        assertEquals(id, (again as AppError.AlreadyInGarage).vehicleId)
    }

    @Test
    fun `decode wraps unexpected failures`() = runTest {
        catalog.failWith = IOException("socket")
        val error = DecodeVinUseCase(catalog, vehicles)(TestData.ACCORD_VIN).exceptionOrNull()
        assertTrue(error is AppError.Unexpected)
    }

    @Test
    fun `adding names the vehicle when no nickname is given and fetches its recalls`() = runTest {
        recalls.published[1] = listOf(recall("19V182000"))
        val id = add(NewVehicle("HONDA", "Accord", 2003, nickname = "  ")).getOrThrow()

        assertEquals("2003 HONDA Accord", vehicles.vehicles.value.single().nickname)
        assertEquals(1, recalls.stored.value[id]?.size)
    }

    @Test
    fun `adding still succeeds when the recall fetch fails`() = runTest {
        recalls.failWith = AppError.Offline()
        assertTrue(add(NewVehicle("FORD", "Focus", 2015, nickname = "Blue")).isSuccess)
        assertEquals(1, recalls.refreshCount)
    }

    @Test
    fun `garage lists urgent recalls first, then most open recalls, then by name`() = runTest {
        recalls.published[1] = listOf(recall("A"), recall("B"))
        recalls.published[2] = listOf(recall("C", parkIt = true))
        add(NewVehicle("FORD", "Focus", 2015, nickname = "b focus"))
        add(NewVehicle("TOYOTA", "Prius", 2010, nickname = "c prius"))
        add(NewVehicle("HONDA", "Fit", 2019, nickname = "A fit"))

        ObserveGarageUseCase(vehicles)().test {
            assertEquals(listOf("c prius", "b focus", "A fit"), awaitItem().map { it.vehicle.nickname })
        }
    }

    @Test
    fun `detail orders recalls open, urgent and newest first, and ends when the vehicle is removed`() = runTest {
        recalls.published[1] = listOf(
            recall("OLD", LocalDate.of(2015, 1, 1)),
            recall("NEW", LocalDate.of(2022, 1, 1)),
            recall("FIRE", LocalDate.of(2010, 1, 1), parkOutside = true),
            recall("DONE", LocalDate.of(2023, 1, 1)),
        )
        val id = add(NewVehicle("HONDA", "Accord", 2003)).getOrThrow()
        AcknowledgeRecallUseCase(recalls)(id, "DONE", true)

        ObserveVehicleDetailUseCase(vehicles, recalls)(id).test {
            val detail = awaitItem()!!
            assertEquals(listOf("FIRE", "NEW", "OLD", "DONE"), detail.recalls.map { it.campaign })
            assertEquals(3, detail.openRecalls.size)
            RemoveVehicleUseCase(vehicles)(id)
            assertNull(awaitItem())
        }
    }

    @Test
    fun `background check reports only new campaigns and carries on past failures`() = runTest {
        recalls.published[1] = listOf(recall("A"))
        add(NewVehicle("HONDA", "Accord", 2003))
        add(NewVehicle("FORD", "Focus", 2015))
        val check = CheckAllRecallsUseCase(vehicles, recalls)

        assertEquals(0, check().newCount)
        recalls.published[1] = listOf(recall("A"), recall("B"))
        val report = check()
        assertEquals(listOf("B"), report.newRecalls.values.single().map { it.campaign })
        assertTrue(report.failed.isEmpty())

        recalls.failWith = AppError.Offline()
        assertEquals(2, check().failed.size)
    }

    @Test
    fun `makes put prefix matches first and models are unique and sorted`() = runTest {
        assertEquals(listOf("HONDA", "DAIHONDA"), GetMakesUseCase(catalog)("hon").getOrThrow().map { it.name })
        assertEquals(listOf("Accord", "Civic", "Pilot"), GetModelsUseCase(catalog)("HONDA", 2003).getOrThrow())
        assertEquals(2027, ModelYears.available(2026).first())
        assertEquals(ModelYears.FIRST, ModelYears.available(2026).last())
    }

    @Test
    fun `settings changes keep the background schedule in line`() = runTest {
        val settings = FakeSettingsRepository()
        val scheduler = FakeRecallCheckScheduler()
        val update = UpdateSettingsUseCase(settings, scheduler)

        update.applySchedule()
        assertEquals(false, scheduler.scheduledWifiOnly)
        update.setWifiOnly(true)
        assertEquals(true, scheduler.scheduledWifiOnly)
        update.setRecallChecks(false)
        assertNull(scheduler.scheduledWifiOnly)
        update.setTheme(ThemePreference.DARK)
        assertEquals(ThemePreference.DARK, settings.settings.value.theme)
    }
}
