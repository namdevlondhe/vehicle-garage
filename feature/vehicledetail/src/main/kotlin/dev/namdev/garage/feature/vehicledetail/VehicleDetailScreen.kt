package dev.namdev.garage.feature.vehicledetail

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.namdev.garage.core.designsystem.ErrorBanner
import dev.namdev.garage.core.designsystem.LoadingState
import dev.namdev.garage.core.designsystem.MakeMonogram
import dev.namdev.garage.core.designsystem.MessageState
import dev.namdev.garage.core.designsystem.PillTone
import dev.namdev.garage.core.designsystem.SpecRow
import dev.namdev.garage.core.designsystem.StatusPill
import dev.namdev.garage.core.designsystem.describe
import dev.namdev.garage.core.model.Vehicle

/** What the user can do on the detail screen; the route forwards these to the ViewModel. */
data class VehicleDetailActions(
    val onBack: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onAcknowledge: (campaign: String, acknowledged: Boolean) -> Unit = { _, _ -> },
    val onRename: (String) -> Unit = {},
    val onRemove: () -> Unit = {},
)

@Composable
fun VehicleDetailRoute(onBack: () -> Unit, viewModel: VehicleDetailViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.events.collect { if (it == VehicleDetailEvent.Removed) onBack() }
    }
    VehicleDetailScreen(
        state,
        VehicleDetailActions(
            onBack = onBack,
            onRefresh = viewModel::refresh,
            onAcknowledge = viewModel::setAcknowledged,
            onRename = viewModel::rename,
            onRemove = viewModel::remove,
        ),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleDetailScreen(state: VehicleDetailUiState, actions: VehicleDetailActions) {
    var renaming by rememberSaveable { mutableStateOf(false) }
    var confirmRemove by rememberSaveable { mutableStateOf(false) }
    val content = state as? VehicleDetailUiState.Content

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(
                    content?.detail?.vehicle?.nickname.orEmpty(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                ) },
                navigationIcon = {
                    IconButton(onClick = actions.onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.detail_back),
                        )
                    }
                },
                actions = {
                    if (content != null) {
                        IconButton(onClick = { renaming = true }) {
                            Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.detail_rename))
                        }
                        IconButton(onClick = { confirmRemove = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.detail_remove))
                        }
                    }
                },
            )
        },
    ) { padding ->
        when (state) {
            VehicleDetailUiState.Loading -> LoadingState(Modifier.padding(padding))
            VehicleDetailUiState.NotFound -> MessageState(
                title = stringResource(R.string.detail_not_found_title),
                body = stringResource(R.string.detail_not_found_body),
                modifier = Modifier.padding(padding),
                actionLabel = stringResource(R.string.detail_back),
                onAction = actions.onBack,
            )
            is VehicleDetailUiState.Content -> PullToRefreshBox(
                isRefreshing = state.refreshing,
                onRefresh = actions.onRefresh,
                modifier = Modifier.padding(padding).fillMaxSize(),
            ) {
                DetailList(state, actions)
            }
        }
    }

    if (renaming && content != null) {
        RenameDialog(content.detail.vehicle.nickname, onDismiss = { renaming = false }) {
            actions.onRename(it)
            renaming = false
        }
    }
    if (confirmRemove && content != null) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            title = { Text(stringResource(R.string.detail_remove_title, content.detail.vehicle.nickname)) },
            text = { Text(stringResource(R.string.detail_remove_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmRemove = false
                    actions.onRemove()
                }) { Text(stringResource(R.string.detail_remove)) }
            },
            dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text(
                stringResource(R.string.detail_cancel),
            ) } },
        )
    }
}

@Composable
private fun DetailList(state: VehicleDetailUiState.Content, actions: VehicleDetailActions) {
    val detail = state.detail
    val resources = LocalContext.current.resources
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { VehicleHeader(detail.vehicle) }
        if (detail.openRecalls.any { it.urgent }) {
            item { UrgentBanner() }
        }
        item {
            RecallsHeader(detail.openRecalls.size, detail.recalls.size, detail.vehicle.recallsCheckedAtMillis)
        }
        state.error?.let { error ->
            item { ErrorBanner(resources.describe(error), onRetry = actions.onRefresh) }
        }
        if (detail.recalls.isEmpty() && detail.vehicle.recallsCheckedAtMillis != null) {
            item { Text(stringResource(R.string.detail_no_recalls), style = MaterialTheme.typography.bodyMedium) }
        }
        items(detail.recalls, key = { it.campaign }) { recall ->
            RecallCard(recall, onAcknowledge = { actions.onAcknowledge(recall.campaign, it) })
        }
        item {
            Text(
                stringResource(R.string.detail_source),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun VehicleHeader(vehicle: Vehicle) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                MakeMonogram(vehicle.make)
                Column {
                    Text(
                        listOfNotNull(vehicle.title, vehicle.spec?.trim).joinToString(" "),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    vehicle.vin?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            vehicle.spec?.let { spec ->
                Column(Modifier.padding(top = 8.dp)) {
                    spec.bodyClass?.let { SpecRow(stringResource(R.string.spec_body), it) }
                    spec.engine?.let { SpecRow(stringResource(R.string.spec_engine), it) }
                    spec.fuelType?.let { SpecRow(stringResource(R.string.spec_fuel), it) }
                    spec.transmission?.let { SpecRow(stringResource(R.string.spec_transmission), it) }
                    spec.driveType?.let { SpecRow(stringResource(R.string.spec_drive), it) }
                    spec.plant?.let { SpecRow(stringResource(R.string.spec_plant), it) }
                }
            }
        }
    }
}

@Composable
private fun UrgentBanner() {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(R.string.detail_urgent_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Text(
                stringResource(R.string.detail_urgent_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}

@Composable
private fun RecallsHeader(open: Int, total: Int, checkedAt: Long?) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.detail_recalls), style = MaterialTheme.typography.titleLarge)
            Text(
                when {
                    checkedAt == null -> stringResource(R.string.detail_not_checked)
                    System.currentTimeMillis() - checkedAt < DateUtils.MINUTE_IN_MILLIS ->
                        stringResource(R.string.detail_checked_now)
                    else -> stringResource(
                        R.string.detail_checked,
                        DateUtils.getRelativeTimeSpanString(checkedAt).toString(),
                    )
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (total > 0) {
            StatusPill(
                pluralStringResource(R.plurals.detail_open, open, open),
                if (open > 0) PillTone.Warning else PillTone.Ok,
            )
        }
    }
}

@Composable
private fun RenameDialog(current: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.detail_rename)) },
        text = { OutlinedTextField(value = name, onValueChange = { name = it.take(MAX_NICKNAME) }, singleLine = true) },
        confirmButton = { TextButton(
            onClick = { onConfirm(name) },
            enabled = name.isNotBlank(),
        ) { Text(stringResource(R.string.detail_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.detail_cancel)) } },
    )
}

private const val MAX_NICKNAME = 40
