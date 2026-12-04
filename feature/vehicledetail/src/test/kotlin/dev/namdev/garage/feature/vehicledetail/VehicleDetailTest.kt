package dev.namdev.garage.feature.vehicledetail

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import dev.namdev.garage.core.domain.AcknowledgeRecallUseCase
import dev.namdev.garage.core.domain.AppError
import dev.namdev.garage.core.domain.ObserveVehicleDetailUseCase
import dev.namdev.garage.core.domain.RefreshRecallsUseCase
import dev.namdev.garage.core.domain.RemoveVehicleUseCase
import dev.namdev.garage.core.domain.RenameVehicleUseCase
import dev.namdev.garage.core.model.NewVehicle
import dev.namdev.garage.core.model.Vehicle
import dev.namdev.garage.core.model.VehicleDetail
import dev.namdev.garage.core.testing.FakeRecallRepository
import dev.namdev.garage.core.testing.FakeVehicleRepository
import dev.namdev.garage.core.testing.MainDispatcherRule
import dev.namdev.garage.core.testing.TestData.recall
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class VehicleDetailTest {
    @get:Rule
    val main = MainDispatcherRule()

    @get:Rule
    val compose = createComposeRule()

    private val now = Instant.parse("2026-12-04T10:00:00Z")
    private val recalls = FakeRecallRepository()
    private val vehicles = FakeVehicleRepository(recalls)

    private fun viewModel(id: Long = 1) = VehicleDetailViewModel(
        SavedStateHandle(mapOf("vehicleId" to id)),
        ObserveVehicleDetailUseCase(vehicles, recalls),
        RefreshRecallsUseCase(recalls),
        AcknowledgeRecallUseCase(recalls),
        RenameVehicleUseCase(vehicles),
        RemoveVehicleUseCase(vehicles),
        Clock.fixed(now, ZoneOffset.UTC),
    )

    private suspend fun addAccord(checkedAt: Long? = null): Long {
        val id = vehicles.add(NewVehicle("HONDA", "Accord", 2003, "Daily"))
        vehicles.vehicles.update { list -> list.map { it.copy(recallsCheckedAtMillis = checkedAt) } }
        return id
    }

    @Test
    fun `refreshes on open when never checked, and keeps the error for the screen`() = runTest {
        val id = addAccord()
        recalls.published[id] = listOf(recall("A"))
        val vm = viewModel(id)
        vm.uiState.test {
            val content = expectMostRecentItem() as VehicleDetailUiState.Content
            assertEquals(listOf("A"), content.detail.recalls.map { it.campaign })
            assertEquals(1, recalls.refreshCount)

            recalls.failWith = AppError.Offline()
            vm.refresh()
            val failed = expectMostRecentItem() as VehicleDetailUiState.Content
            assertTrue(failed.error is AppError.Offline)
            assertEquals("cached recalls stay visible", 1, failed.detail.recalls.size)
        }
    }

    @Test
    fun `does not refresh on open when the last check is recent`() = runTest {
        val id = addAccord(checkedAt = now.toEpochMilli() - 60_000)
        viewModel(id).uiState.test {
            assertTrue(expectMostRecentItem() is VehicleDetailUiState.Content)
            assertEquals(0, recalls.refreshCount)
        }
    }

    @Test
    fun `acknowledging, renaming and removing`() = runTest {
        val id = addAccord()
        recalls.published[id] = listOf(recall("A"), recall("B"))
        val vm = viewModel(id)
        vm.uiState.test {
            vm.setAcknowledged("A", true)
            vm.rename("  Blue  ")
            val content = expectMostRecentItem() as VehicleDetailUiState.Content
            assertEquals(listOf("B"), content.detail.openRecalls.map { it.campaign })
            assertEquals("Blue", content.detail.vehicle.nickname)
        }
        vm.events.test {
            vm.remove()
            assertEquals(VehicleDetailEvent.Removed, awaitItem())
        }
        assertTrue(vehicles.vehicles.value.isEmpty())
    }

    @Test
    fun `screen warns about urgent recalls and expands a recall to show the fix`() {
        var acknowledged: Pair<String, Boolean>? = null
        val vehicle = Vehicle(1, "Daily", "HONDA", "Accord", 2003, recallsCheckedAtMillis = now.toEpochMilli())
        compose.setContent {
            VehicleDetailScreen(
                VehicleDetailUiState.Content(VehicleDetail(vehicle, listOf(recall("19V182000", parkIt = true)))),
                VehicleDetailActions(onAcknowledge = { c, a -> acknowledged = c to a }),
            )
        }
        compose.onNodeWithText("Safety warning").assertIsDisplayed()
        compose.onNodeWithText("Do not drive").assertIsDisplayed()
        compose.onNodeWithText("Air bags").performClick()
        compose.onNodeWithText("Remedy of 19V182000").assertIsDisplayed()
        compose.onNodeWithText("Mark as done").assertIsDisplayed()
        compose.onNodeWithText("Mark as done").performClick()
        assertEquals("19V182000" to true, acknowledged)
    }
}
