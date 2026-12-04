package dev.namdev.garage.feature.garage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.namdev.garage.core.designsystem.LoadingState
import dev.namdev.garage.core.designsystem.MakeMonogram
import dev.namdev.garage.core.designsystem.MessageState
import dev.namdev.garage.core.designsystem.PillTone
import dev.namdev.garage.core.designsystem.StatusPill
import dev.namdev.garage.core.model.GarageItem

@Composable
fun GarageRoute(
    onAddVehicle: () -> Unit,
    onOpenVehicle: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: GarageViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    GarageScreen(state, onAddVehicle, onOpenVehicle, onOpenSettings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GarageScreen(
    state: GarageUiState,
    onAddVehicle: () -> Unit,
    onOpenVehicle: (Long) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val scroll = TopAppBarDefaults.enterAlwaysScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.garage_title)) },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.garage_settings))
                    }
                },
                scrollBehavior = scroll,
            )
        },
        floatingActionButton = {
            // The content-slot overload: the icon/text overload hides its label inside AnimatedVisibility,
            // which left the button without an accessible name.
            ExtendedFloatingActionButton(onClick = onAddVehicle) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.garage_add_vehicle))
            }
        },
    ) { padding ->
        when (state) {
            GarageUiState.Loading -> LoadingState(Modifier.padding(padding))
            GarageUiState.Empty -> MessageState(
                title = stringResource(R.string.garage_empty_title),
                body = stringResource(R.string.garage_empty_body),
                modifier = Modifier.padding(padding),
                icon = Icons.Filled.Info,
            )
            is GarageUiState.Content -> LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = padding.calculateTopPadding() + 8.dp,
                    bottom = 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(
                    state.items,
                    key = { it.vehicle.id },
                ) { item -> VehicleCard(item) { onOpenVehicle(item.vehicle.id) } }
            }
        }
    }
}

@Composable
private fun VehicleCard(item: GarageItem, onClick: () -> Unit) {
    val vehicle = item.vehicle
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MakeMonogram(vehicle.make)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    vehicle.nickname,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    listOfNotNull(
                        vehicle.title,
                        vehicle.vin?.let { stringResource(R.string.garage_vin_suffix, it.takeLast(VIN_TAIL)) },
                    )
                        .joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                RecallPill(item)
            }
        }
    }
}

@Composable
private fun RecallPill(item: GarageItem) {
    when {
        item.urgent -> StatusPill(stringResource(R.string.garage_urgent), PillTone.Danger)
        item.openRecalls > 0 -> StatusPill(
            pluralStringResource(R.plurals.garage_open_recalls, item.openRecalls, item.openRecalls),
            PillTone.Warning,
        )
        item.vehicle.recallsCheckedAtMillis == null -> StatusPill(
            stringResource(R.string.garage_not_checked),
            PillTone.Neutral,
        )
        else -> StatusPill(stringResource(R.string.garage_no_recalls), PillTone.Ok)
    }
}

private const val VIN_TAIL = 6
