package dev.namdev.garage.feature.vehicledetail

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.namdev.garage.core.designsystem.PillTone
import dev.namdev.garage.core.designsystem.StatusPill
import dev.namdev.garage.core.model.Recall
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** One recall: what fails, then on tap what can happen and what the fix is. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RecallCard(recall: Recall, onAcknowledge: (Boolean) -> Unit) {
    var expanded by rememberSaveable(recall.campaign) { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    Card(
        onClick = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        colors = if (recall.acknowledged) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        } else {
            CardDefaults.cardColors()
        },
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                recall.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                listOfNotNull(
                    stringResource(R.string.recall_campaign, recall.campaign),
                    recall.reportedOn?.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)),
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (recall.parkIt) StatusPill(stringResource(R.string.recall_park_it), PillTone.Danger)
                if (recall.parkOutside) StatusPill(stringResource(R.string.recall_park_outside), PillTone.Danger)
                if (recall.overTheAir) StatusPill(stringResource(R.string.recall_ota), PillTone.Neutral)
                if (recall.acknowledged) StatusPill(stringResource(R.string.recall_done), PillTone.Ok)
            }
            if (expanded) {
                Section(R.string.recall_summary, recall.summary)
                Section(R.string.recall_consequence, recall.consequence)
                Section(R.string.recall_remedy, recall.remedy)
                if (recall.notes.isNotBlank()) Section(R.string.recall_notes, recall.notes)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // The whole row toggles, so the label is a touch target too.
                    Row(
                        Modifier
                            .weight(1f)
                            .toggleable(recall.acknowledged, role = Role.Checkbox, onValueChange = onAcknowledge),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = recall.acknowledged,
                            onCheckedChange = null,
                            modifier = Modifier.padding(12.dp),
                        )
                        Text(stringResource(R.string.recall_mark_done), style = MaterialTheme.typography.bodyMedium)
                    }
                    TextButton(
                        onClick = { uriHandler.openUri("https://www.nhtsa.gov/recalls?nhtsaId=${recall.campaign}") },
                    ) {
                        Text(stringResource(R.string.recall_open_nhtsa))
                    }
                }
            } else {
                Text(
                    recall.summary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun Section(title: Int, body: String) {
    if (body.isBlank()) return
    Column(Modifier.padding(top = 4.dp)) {
        Text(
            stringResource(title),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(body, style = MaterialTheme.typography.bodyMedium)
    }
}
