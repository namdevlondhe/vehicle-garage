package dev.namdev.garage.feature.garage

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.cash.turbine.test
import dev.namdev.garage.core.domain.ObserveGarageUseCase
import dev.namdev.garage.core.model.GarageItem
import dev.namdev.garage.core.model.NewVehicle
import dev.namdev.garage.core.model.Vehicle
import dev.namdev.garage.core.testing.FakeRecallRepository
import dev.namdev.garage.core.testing.FakeVehicleRepository
import dev.namdev.garage.core.testing.MainDispatcherRule
import dev.namdev.garage.core.testing.TestData.recall
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class GarageTest {
    @get:Rule
    val main = MainDispatcherRule()

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `view model moves from loading to empty to content`() = runTest {
        val recalls = FakeRecallRepository()
        val vehicles = FakeVehicleRepository(recalls)
        val viewModel = GarageViewModel(ObserveGarageUseCase(vehicles))

        viewModel.uiState.test {
            assertEquals(GarageUiState.Empty, awaitItem())
            recalls.published[1] = listOf(recall("A"), recall("B"))
            vehicles.add(NewVehicle("HONDA", "Accord", 2003, "Daily"))
            recalls.refresh(1)
            val content = expectMostRecentItem() as GarageUiState.Content
            assertEquals(2, content.openRecalls)
        }
    }

    @Test
    fun `cards show recall status and open the vehicle`() {
        var opened = -1L
        val checked = 1L
        compose.setContent {
            GarageScreen(
                GarageUiState.Content(
                    listOf(
                        GarageItem(
                            Vehicle(
                                1,
                                "Daily",
                                "HONDA",
                                "Accord",
                                2003,
                                "1HGCM82633A004352",
                                recallsCheckedAtMillis = checked,
                            ),
                            2,
                            urgent = false,
                        ),
                        GarageItem(
                            Vehicle(2, "Weekend", "FORD", "Mustang", 1995, recallsCheckedAtMillis = checked),
                            1,
                            urgent = true,
                        ),
                        GarageItem(Vehicle(3, "New one", "TOYOTA", "Prius", 2010), 0, urgent = false),
                    ),
                ),
                onAddVehicle = {},
                onOpenVehicle = { opened = it },
                onOpenSettings = {},
            )
        }
        compose.onNodeWithText("2003 HONDA Accord · VIN …004352").assertIsDisplayed()
        compose.onNodeWithText("2 open recalls").assertIsDisplayed()
        compose.onNodeWithText("Recall: do not drive or park outside").assertIsDisplayed()
        compose.onNodeWithText("Recalls not checked yet").assertIsDisplayed()
        compose.onNodeWithText("Weekend").performClick()
        assertEquals(2L, opened)
    }

    @Test
    fun `empty garage explains what to do`() {
        compose.setContent { GarageScreen(GarageUiState.Empty, {}, {}, {}) }
        compose.onNodeWithText("No vehicles yet").assertIsDisplayed()
        compose.onNodeWithText("Add vehicle").assertIsDisplayed()
    }
}
