package dev.namdev.garage.feature.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.namdev.garage.core.designsystem.LoadingState
import dev.namdev.garage.core.model.ThemePreference
import dev.namdev.garage.core.model.UserSettings

@Composable
fun SettingsRoute(onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    SettingsScreen(
        settings = settings,
        onBack = onBack,
        onTheme = viewModel::setTheme,
        onRecallChecks = { enabled ->
            viewModel.setRecallChecks(enabled)
            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onWifiOnly = viewModel::setWifiOnly,
        onCheckNow = viewModel::checkNow,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: UserSettings?,
    onBack: () -> Unit,
    onTheme: (ThemePreference) -> Unit,
    onRecallChecks: (Boolean) -> Unit,
    onWifiOnly: (Boolean) -> Unit,
    onCheckNow: () -> Unit = {},
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.settings_back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        if (settings == null) {
            LoadingState(Modifier.padding(padding))
            return@Scaffold
        }
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState())) {
            Header(stringResource(R.string.settings_recalls))
            SwitchRow(
                title = stringResource(R.string.settings_recall_checks),
                summary = stringResource(R.string.settings_recall_checks_summary),
                checked = settings.recallChecks,
                onChange = onRecallChecks,
            )
            SwitchRow(
                title = stringResource(R.string.settings_wifi_only),
                summary = stringResource(R.string.settings_wifi_only_summary),
                checked = settings.wifiOnly,
                enabled = settings.recallChecks,
                onChange = onWifiOnly,
            )
            var checking by rememberSaveable { mutableStateOf(false) }
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_check_now)) },
                supportingContent = {
                    Text(
                        stringResource(
                            if (checking) R.string.settings_check_now_started else R.string.settings_check_now_summary,
                        ),
                    )
                },
                modifier = Modifier.clickable(enabled = !checking, role = Role.Button) {
                    checking = true
                    onCheckNow()
                },
            )
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Header(stringResource(R.string.settings_theme))
            Column(Modifier.selectableGroup()) {
                ThemePreference.entries.forEach { theme ->
                    ListItem(
                        headlineContent = { Text(stringResource(theme.label())) },
                        leadingContent = { RadioButton(selected = settings.theme == theme, onClick = null) },
                        modifier = Modifier.selectable(
                            settings.theme == theme,
                            role = Role.RadioButton,
                        ) { onTheme(theme) },
                    )
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Header(stringResource(R.string.settings_about))
            Text(
                stringResource(R.string.settings_about_body),
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun ThemePreference.label(): Int = when (this) {
    ThemePreference.SYSTEM -> R.string.settings_theme_system
    ThemePreference.LIGHT -> R.string.settings_theme_light
    ThemePreference.DARK -> R.string.settings_theme_dark
}

@Composable
private fun Header(text: String) {
    Text(
        text,
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun SwitchRow(
    title: String,
    summary: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(summary) },
        trailingContent = { Switch(checked = checked, onCheckedChange = null, enabled = enabled) },
        modifier = Modifier.toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange),
    )
}
