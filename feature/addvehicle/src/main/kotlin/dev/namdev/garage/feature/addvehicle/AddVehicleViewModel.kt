package dev.namdev.garage.feature.addvehicle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.namdev.garage.core.domain.AddVehicleUseCase
import dev.namdev.garage.core.domain.AppError
import dev.namdev.garage.core.domain.DecodeVinUseCase
import dev.namdev.garage.core.domain.GetMakesUseCase
import dev.namdev.garage.core.domain.GetModelsUseCase
import dev.namdev.garage.core.domain.MakeSearch
import dev.namdev.garage.core.domain.ModelYears
import dev.namdev.garage.core.domain.VinCheck
import dev.namdev.garage.core.domain.VinValidator
import dev.namdev.garage.core.model.Make
import dev.namdev.garage.core.model.NewVehicle
import dev.namdev.garage.core.model.VehicleSpec
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class AddMode { Vin, Model }

data class AddVehicleUiState(
    val mode: AddMode = AddMode.Vin,
    // By VIN
    val vin: String = "",
    /** Shown once the VIN is complete or the user tried to decode it. */
    val vinProblem: VinCheck? = null,
    val decoding: Boolean = false,
    val decoded: VehicleSpec? = null,
    // By model
    val years: List<Int> = ModelYears.available(),
    val year: Int? = null,
    val makeQuery: String = "",
    val makes: List<Make> = emptyList(),
    val loadingMakes: Boolean = false,
    val make: Make? = null,
    val models: List<String> = emptyList(),
    val loadingModels: Boolean = false,
    val model: String? = null,
    // Both
    val nickname: String = "",
    val saving: Boolean = false,
    val error: Throwable? = null,
) {
    /** The vehicle that Save would add, or null while something is missing. */
    val pending: NewVehicle?
        get() = when (mode) {
            AddMode.Vin -> decoded?.let { NewVehicle(it.make, it.model, it.year, nickname, it) }
            AddMode.Model -> if (year != null && make != null && model != null) {
                NewVehicle(make.name, model, year, nickname)
            } else {
                null
            }
        }

    val canSave: Boolean get() = pending != null && !saving

    /** Makes matching what the user typed, best matches first. */
    val makeSuggestions: List<Make> get() = MakeSearch.filter(makes, makeQuery)
    val vinComplete: Boolean get() = vin.length == VinValidator.LENGTH

    val modelChoosable: Boolean get() = year != null && make != null

    /** The catalogue answered, with nothing: worth saying so rather than showing an empty list. */
    val noModelsFound: Boolean get() = modelChoosable && !loadingModels && models.isEmpty()
}

sealed interface AddVehicleEvent {
    data class Saved(val vehicleId: Long) : AddVehicleEvent
}

@HiltViewModel
class AddVehicleViewModel @Inject constructor(
    private val decodeVin: DecodeVinUseCase,
    private val getMakes: GetMakesUseCase,
    private val getModels: GetModelsUseCase,
    private val addVehicle: AddVehicleUseCase,
) : ViewModel(), AddVehicleActions {

    private val _state = MutableStateFlow(AddVehicleUiState())
    val uiState: StateFlow<AddVehicleUiState> = _state.asStateFlow()

    private val _events = Channel<AddVehicleEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var modelsJob: Job? = null

    override fun onModeChange(mode: AddMode) {
        _state.update { it.copy(mode = mode, error = null) }
        if (mode == AddMode.Model && _state.value.makes.isEmpty()) loadMakes()
    }

    override fun onVinChange(input: String) {
        val vin = VinValidator.normalize(input).take(VinValidator.LENGTH)
        // A wrong length is only worth saying once the VIN is complete or the user presses Look up.
        val problem = VinValidator.check(vin).takeIf {
            it is VinCheck.InvalidCharacters || (it !is VinCheck.Valid && vin.length == VinValidator.LENGTH)
        }
        _state.update {
            it.copy(
                vin = vin,
                vinProblem = problem,
                decoded = null,
                error = null,
            )
        }
    }

    override fun decode() {
        val vin = _state.value.vin
        val check = VinValidator.check(vin)
        if (check !is VinCheck.Valid) {
            _state.update { it.copy(vinProblem = check) }
            return
        }
        _state.update { it.copy(decoding = true, error = null, vinProblem = null) }
        viewModelScope.launch {
            decodeVin(vin)
                .onSuccess { spec -> _state.update { it.copy(decoding = false, decoded = spec) } }
                .onFailure { error -> _state.update { it.copy(decoding = false, error = error) } }
        }
    }

    override fun loadMakes() {
        _state.update { it.copy(loadingMakes = true, error = null) }
        viewModelScope.launch {
            getMakes()
                .onSuccess { makes -> _state.update { it.copy(loadingMakes = false, makes = makes) } }
                .onFailure { error -> _state.update { it.copy(loadingMakes = false, error = error) } }
        }
    }

    override fun onYearSelected(year: Int) {
        _state.update { it.copy(year = year, model = null, models = emptyList()) }
        loadModels()
    }

    override fun onMakeQueryChange(query: String) {
        val exact = _state.value.makes.find { it.name.equals(query.trim(), ignoreCase = true) }
        if (exact != null) {
            onMakeSelected(exact)
        } else {
            _state.update { it.copy(makeQuery = query, make = null, model = null, models = emptyList()) }
        }
    }

    override fun onMakeSelected(make: Make) {
        _state.update { it.copy(make = make, makeQuery = make.name, model = null, models = emptyList()) }
        loadModels()
    }

    override fun onModelSelected(model: String) = _state.update { it.copy(model = model) }

    override fun onNicknameChange(nickname: String) = _state.update { it.copy(nickname = nickname.take(MAX_NICKNAME)) }

    fun dismissError() = _state.update { it.copy(error = null) }

    override fun save() {
        val vehicle = _state.value.pending ?: return
        if (_state.value.saving) return
        _state.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            addVehicle(vehicle)
                .onSuccess { id ->
                    _state.update { it.copy(saving = false) }
                    _events.send(AddVehicleEvent.Saved(id))
                }
                .onFailure { error -> _state.update { it.copy(saving = false, error = error) } }
        }
    }

    /** Lets the user jump to the vehicle that is already in the garage. */
    fun existingVehicleId(): Long? = (_state.value.error as? AppError.AlreadyInGarage)?.vehicleId

    private fun loadModels() {
        val state = _state.value
        val year = state.year ?: return
        val make = state.make ?: return
        modelsJob?.cancel()
        _state.update { it.copy(loadingModels = true) }
        modelsJob = viewModelScope.launch {
            getModels(make.name, year)
                .onSuccess { models -> _state.update { it.copy(loadingModels = false, models = models) } }
                .onFailure { error -> _state.update { it.copy(loadingModels = false, error = error) } }
        }
    }

    private companion object {
        const val MAX_NICKNAME = 40
    }
}
