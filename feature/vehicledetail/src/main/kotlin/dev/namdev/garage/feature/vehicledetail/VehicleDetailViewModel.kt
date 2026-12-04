package dev.namdev.garage.feature.vehicledetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.namdev.garage.core.domain.AcknowledgeRecallUseCase
import dev.namdev.garage.core.domain.ObserveVehicleDetailUseCase
import dev.namdev.garage.core.domain.RefreshRecallsUseCase
import dev.namdev.garage.core.domain.RemoveVehicleUseCase
import dev.namdev.garage.core.domain.RenameVehicleUseCase
import dev.namdev.garage.core.model.VehicleDetail
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import javax.inject.Inject

sealed interface VehicleDetailUiState {
    data object Loading : VehicleDetailUiState
    data object NotFound : VehicleDetailUiState
    data class Content(
        val detail: VehicleDetail,
        val refreshing: Boolean = false,
        val error: Throwable? = null,
    ) : VehicleDetailUiState
}

sealed interface VehicleDetailEvent {
    data object Removed : VehicleDetailEvent
}

private data class Transient(val refreshing: Boolean = false, val error: Throwable? = null)

/**
 * Shows the stored recalls at once and refreshes them in the background when the last check is stale:
 * the screen works offline and stays current online.
 */
@HiltViewModel
class VehicleDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeDetail: ObserveVehicleDetailUseCase,
    private val refreshRecalls: RefreshRecallsUseCase,
    private val acknowledgeRecall: AcknowledgeRecallUseCase,
    private val renameVehicle: RenameVehicleUseCase,
    private val removeVehicle: RemoveVehicleUseCase,
    private val clock: Clock,
) : ViewModel() {

    val vehicleId: Long = savedStateHandle.toRoute<VehicleDetailDestination>().vehicleId

    private val transient = MutableStateFlow(Transient())
    private var removing = false

    private val _events = Channel<VehicleDetailEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val detail = observeDetail(vehicleId)

    val uiState: StateFlow<VehicleDetailUiState> = combine(detail, transient) { detail, t ->
        when {
            detail == null -> VehicleDetailUiState.NotFound
            else -> VehicleDetailUiState.Content(detail, t.refreshing, t.error)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), VehicleDetailUiState.Loading)

    init {
        viewModelScope.launch {
            val checkedAt = detail.first()?.vehicle?.recallsCheckedAtMillis
            if (checkedAt == null || clock.millis() - checkedAt > STALE_AFTER_MS) refresh()
        }
    }

    fun refresh() {
        if (transient.value.refreshing) return
        transient.update { Transient(refreshing = true) }
        viewModelScope.launch {
            val result = refreshRecalls(vehicleId)
            transient.update { Transient(refreshing = false, error = result.exceptionOrNull()) }
        }
    }

    fun dismissError() = transient.update { it.copy(error = null) }

    fun setAcknowledged(campaign: String, acknowledged: Boolean) {
        viewModelScope.launch { acknowledgeRecall(vehicleId, campaign, acknowledged) }
    }

    fun rename(nickname: String) {
        viewModelScope.launch { renameVehicle(vehicleId, nickname) }
    }

    fun remove() {
        if (removing) return
        removing = true
        viewModelScope.launch {
            removeVehicle(vehicleId)
            _events.send(VehicleDetailEvent.Removed)
        }
    }

    companion object {
        const val STALE_AFTER_MS = 6 * 60 * 60 * 1000L
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}

