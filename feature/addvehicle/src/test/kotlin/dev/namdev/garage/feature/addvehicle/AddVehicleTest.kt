package dev.namdev.garage.feature.addvehicle

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import app.cash.turbine.test
import dev.namdev.garage.core.domain.AddVehicleUseCase
import dev.namdev.garage.core.domain.AppError
import dev.namdev.garage.core.domain.DecodeVinUseCase
import dev.namdev.garage.core.domain.GetMakesUseCase
import dev.namdev.garage.core.domain.GetModelsUseCase
import dev.namdev.garage.core.domain.VinCheck
import dev.namdev.garage.core.model.Make
import dev.namdev.garage.core.model.NewVehicle
import dev.namdev.garage.core.testing.FakeCatalogRepository
import dev.namdev.garage.core.testing.FakeRecallRepository
import dev.namdev.garage.core.testing.FakeVehicleRepository
import dev.namdev.garage.core.testing.MainDispatcherRule
import dev.namdev.garage.core.testing.TestData
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class AddVehicleTest {
    @get:Rule
    val main = MainDispatcherRule()

    @get:Rule
    val compose = createComposeRule()

    private val recalls = FakeRecallRepository()
    private val vehicles = FakeVehicleRepository(recalls)
    private val catalog = FakeCatalogRepository()

    private fun viewModel() = AddVehicleViewModel(
        DecodeVinUseCase(catalog, vehicles),
        GetMakesUseCase(catalog),
        GetModelsUseCase(catalog),
        AddVehicleUseCase(vehicles, recalls),
    )

    @Test
    fun `VIN problems show at the right moment`() {
        val vm = viewModel()
        vm.onVinChange("1hgcm 8263")
        assertNull(vm.uiState.value.vinProblem)
        assertEquals("1HGCM8263", vm.uiState.value.vin)

        vm.onVinChange("1HGCMO")
        assertEquals(VinCheck.InvalidCharacters(setOf('O')), vm.uiState.value.vinProblem)

        vm.onVinChange("1HGCM8263")
        vm.decode()
        assertEquals(VinCheck.WrongLength(9), vm.uiState.value.vinProblem)

        vm.onVinChange("1HGCM82633A004353")
        assertEquals(VinCheck.BadCheckDigit('5', '3'), vm.uiState.value.vinProblem)
        vm.onVinChange("1HGCM82633A0043521234")
        assertEquals(17, vm.uiState.value.vin.length)
    }

    @Test
    fun `decoding then saving adds the vehicle and reports its id`() = runTest {
        val vm = viewModel()
        vm.onVinChange(TestData.ACCORD_VIN)
        vm.decode()
        assertEquals(TestData.accordSpec, vm.uiState.value.decoded)
        assertTrue(vm.uiState.value.canSave)

        vm.onNicknameChange("Daily")
        vm.events.test {
            vm.save()
            assertEquals(AddVehicleEvent.Saved(1), awaitItem())
        }
        assertEquals("Daily", vehicles.vehicles.value.single().nickname)
        assertEquals(TestData.ACCORD_VIN, vehicles.vehicles.value.single().vin)
    }

    @Test
    fun `a VIN already in the garage offers the existing vehicle`() = runTest {
        vehicles.add(NewVehicle("HONDA", "Accord", 2003, "Old", TestData.accordSpec))
        val vm = viewModel()
        vm.onVinChange(TestData.ACCORD_VIN)
        vm.decode()
        assertTrue(vm.uiState.value.error is AppError.AlreadyInGarage)
        assertEquals(1L, vm.existingVehicleId())
    }

    @Test
    fun `browsing loads makes once, then models for the chosen year and make`() = runTest {
        val vm = viewModel()
        vm.onModeChange(AddMode.Model)
        assertEquals(4, vm.uiState.value.makes.size)

        vm.onMakeQueryChange("hon")
        assertEquals(listOf("HONDA", "DAIHONDA"), vm.uiState.value.makeSuggestions.map { it.name })
        vm.onMakeSelected(Make(474, "HONDA"))
        assertTrue(vm.uiState.value.models.isEmpty())
        vm.onYearSelected(2003)
        assertEquals(listOf("Accord", "Civic", "Pilot"), vm.uiState.value.models)

        vm.onMakeQueryChange("toyota")
        assertEquals("typing a full name selects it", "TOYOTA", vm.uiState.value.make?.name)
        vm.onMakeSelected(Make(474, "HONDA"))

        vm.onModelSelected("Civic")
        assertEquals(NewVehicle("HONDA", "Civic", 2003), vm.uiState.value.pending)
        vm.onYearSelected(2004)
        assertNull("changing the year clears the model", vm.uiState.value.pending)
    }

    @Test
    fun `catalogue errors are kept for the screen to show`() {
        catalog.failWith = AppError.Offline()
        val vm = viewModel()
        vm.onModeChange(AddMode.Model)
        assertTrue(vm.uiState.value.error is AppError.Offline)
        assertTrue(vm.uiState.value.makes.isEmpty())
    }

    @Test
    fun `screen guides the user from typing a VIN to saving`() {
        val vm = viewModel()
        compose.setContent {
            val state by vm.uiState.collectAsState()
            AddVehicleScreen(state, vm, onBack = {}, onOpenExisting = {})
        }
        compose.onNodeWithText("Look up").assertIsNotEnabled()
        compose.onNodeWithTag("vin").performTextInput("1HGCM82633A004353")
        compose.onNodeWithText(
            "This VIN doesn't add up: the 9th character should be 5. Check for a typo.",
        ).assertIsDisplayed()

        vm.onVinChange(TestData.ACCORD_VIN)
        compose.onNodeWithText("Look up").assertIsEnabled().performClick()
        compose.onNodeWithText("2003 HONDA Accord EX-V6").assertIsDisplayed()
        compose.onNodeWithText("3.0 L V6, 240 hp").assertIsDisplayed()
        compose.onNodeWithText("Add to garage").assertIsEnabled()
    }
}
