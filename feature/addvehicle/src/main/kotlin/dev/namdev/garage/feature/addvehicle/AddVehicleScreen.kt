package dev.namdev.garage.feature.addvehicle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.namdev.garage.core.designsystem.ErrorBanner
import dev.namdev.garage.core.designsystem.SpecRow
import dev.namdev.garage.core.designsystem.describe
import dev.namdev.garage.core.domain.AppError
import dev.namdev.garage.core.domain.VinValidator
import dev.namdev.garage.core.model.Make
import dev.namdev.garage.core.model.VehicleSpec

/** Callbacks from the add-vehicle screen; the ViewModel implements them. */
interface AddVehicleActions {
    fun onModeChange(mode: AddMode)
    fun onVinChange(input: String)
    fun decode()
    fun loadMakes()
    fun onYearSelected(year: Int)
    fun onMakeQueryChange(query: String)
    fun onMakeSelected(make: Make)
    fun onModelSelected(model: String)
    fun onNicknameChange(nickname: String)
    fun save()
}

@Composable
fun AddVehicleRoute(
    onBack: () -> Unit,
    onSaved: (Long) -> Unit,
    viewModel: AddVehicleViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is AddVehicleEvent.Saved -> onSaved(event.vehicleId)
            }
        }
    }
    AddVehicleScreen(state, viewModel, onBack, onOpenExisting = onSaved)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddVehicleScreen(
    state: AddVehicleUiState,
    actions: AddVehicleActions,
    onBack: () -> Unit,
    onOpenExisting: (Long) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.add_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.add_back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                AddMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = state.mode == mode,
                        onClick = { actions.onModeChange(mode) },
                        shape = SegmentedButtonDefaults.itemShape(index, AddMode.entries.size),
                    ) {
                        Text(
                            stringResource(if (mode == AddMode.Vin) R.string.add_mode_vin else R.string.add_mode_model),
                        )
                    }
                }
            }
            state.error?.let { error ->
                val existing = (error as? AppError.AlreadyInGarage)?.vehicleId
                ErrorBanner(LocalContext.current.resources.describe(error), onRetry = null)
                if (existing != null) {
                    TextButton(onClick = { onOpenExisting(existing) }) { Text(
                        stringResource(R.string.add_open_existing),
                    ) }
                }
            }
            when (state.mode) {
                AddMode.Vin -> VinForm(state, actions)
                AddMode.Model -> ModelForm(state, actions)
            }
            val pending = state.pending
            if (pending != null) {
                OutlinedTextField(
                    value = state.nickname,
                    onValueChange = actions::onNicknameChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.add_nickname)) },
                    placeholder = { Text("${pending.year} ${pending.make} ${pending.model}") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { actions.save() }),
                )
                Button(onClick = actions::save, enabled = state.canSave, modifier = Modifier.fillMaxWidth()) {
                    if (state.saving) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text(stringResource(R.string.add_save))
                    }
                }
            }
        }
    }
}

@Composable
private fun VinForm(state: AddVehicleUiState, actions: AddVehicleActions) {
    val resources = LocalContext.current.resources
    val focus = LocalFocusManager.current
    val problem = state.vinProblem?.let { resources.describe(it) }
    val lookUp = {
        focus.clearFocus()
        actions.decode()
    }
    Text(
        stringResource(R.string.add_vin_help),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    OutlinedTextField(
        value = state.vin,
        onValueChange = actions::onVinChange,
        modifier = Modifier.fillMaxWidth().testTag("vin"),
        label = { Text(stringResource(R.string.add_vin_label)) },
        singleLine = true,
        isError = problem != null,
        supportingText = { Text(problem ?: "${state.vin.length} / ${VinValidator.LENGTH}") },
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            keyboardType = KeyboardType.Ascii,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Search,
        ),
        keyboardActions = KeyboardActions(onSearch = { lookUp() }),
    )
    if (state.decoded == null) {
        Button(
            onClick = lookUp,
            enabled = state.vinComplete && !state.decoding,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (state.decoding) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                Text(stringResource(R.string.add_decode))
            }
        }
    } else {
        DecodedCard(state.decoded)
    }
}

@Composable
private fun DecodedCard(spec: VehicleSpec) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(
                listOfNotNull("${spec.year} ${spec.make} ${spec.model}", spec.trim).joinToString(" "),
                style = MaterialTheme.typography.titleMedium,
            )
            spec.bodyClass?.let { SpecRow(stringResource(R.string.spec_body), it) }
            spec.engine?.let { SpecRow(stringResource(R.string.spec_engine), it) }
            spec.fuelType?.let { SpecRow(stringResource(R.string.spec_fuel), it) }
            spec.transmission?.let { SpecRow(stringResource(R.string.spec_transmission), it) }
            spec.plant?.let { SpecRow(stringResource(R.string.spec_plant), it) }
        }
    }
}

@Composable
private fun ModelForm(state: AddVehicleUiState, actions: AddVehicleActions) {
    PickerField(
        label = stringResource(R.string.add_year),
        value = state.year?.toString().orEmpty(),
        options = state.years,
        optionLabel = Int::toString,
        onSelect = actions::onYearSelected,
        tag = "year",
    )
    SearchPickerField(
        label = stringResource(R.string.add_make),
        query = state.makeQuery,
        onQueryChange = actions::onMakeQueryChange,
        options = state.makeSuggestions,
        optionLabel = Make::name,
        onSelect = actions::onMakeSelected,
        loading = state.loadingMakes,
        tag = "make",
    )
    if (state.makes.isEmpty() && !state.loadingMakes) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = actions::loadMakes) { Text(stringResource(R.string.add_reload_makes)) }
        }
    }
    PickerField(
        label = stringResource(R.string.add_model),
        value = state.model.orEmpty(),
        options = state.models,
        optionLabel = { it },
        onSelect = actions::onModelSelected,
        enabled = state.modelChoosable,
        loading = state.loadingModels,
        supporting = if (state.noModelsFound) stringResource(R.string.add_no_models) else null,
        tag = "model",
    )
}
