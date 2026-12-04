package dev.namdev.garage.feature.garage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.namdev.garage.core.domain.ObserveGarageUseCase
import dev.namdev.garage.core.model.GarageItem
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface GarageUiState {
    data object Loading : GarageUiState
    data object Empty : GarageUiState
    data class Content(val items: List<GarageItem>) : GarageUiState {
        val openRecalls: Int get() = items.sumOf { it.openRecalls }
    }
}

@HiltViewModel
class GarageViewModel @Inject constructor(observeGarage: ObserveGarageUseCase) : ViewModel() {
    val uiState: StateFlow<GarageUiState> = observeGarage()
        .map { items -> if (items.isEmpty()) GarageUiState.Empty else GarageUiState.Content(items) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), GarageUiState.Loading)

    private companion object {
        /** Keeps the flow alive through configuration changes. */
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
