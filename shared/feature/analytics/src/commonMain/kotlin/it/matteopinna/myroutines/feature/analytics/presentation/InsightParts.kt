package it.matteopinna.myroutines.feature.analytics.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.analytics.domain.Insight
import it.matteopinna.myroutines.feature.analytics.resources.Res
import it.matteopinna.myroutines.feature.analytics.resources.insight_dismiss
import it.matteopinna.myroutines.feature.analytics.resources.insight_mute
import it.matteopinna.myroutines.feature.analytics.resources.insight_why
import it.matteopinna.myroutines.feature.analytics.resources.insights_hidden
import it.matteopinna.myroutines.feature.analytics.resources.insights_hide
import it.matteopinna.myroutines.feature.analytics.resources.insights_muted
import it.matteopinna.myroutines.feature.analytics.resources.insights_show
import it.matteopinna.myroutines.feature.analytics.resources.insights_unmute
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun HiddenInsights(onShow: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(Res.string.insights_hidden),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onShow) { Text(stringResource(Res.string.insights_show)) }
    }
}

@Composable
internal fun InsightCard(
    insight: Insight,
    onDismiss: () -> Unit,
    onMute: () -> Unit,
) {
    var open by rememberSaveable(insight.type, insight.subject) { mutableStateOf(false) }
    Card {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            Icon(Icons.Rounded.Info, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            InsightText(insight, open)
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, stringResource(Res.string.insight_dismiss))
            }
        }
        Row {
            TextButton(onClick = { open = !open }) { Text(stringResource(Res.string.insight_why)) }
            TextButton(onClick = onMute) { Text(stringResource(Res.string.insight_mute)) }
        }
    }
}

@Composable
private fun RowScope.InsightText(
    insight: Insight,
    open: Boolean,
) {
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
        Text(insight.text(), style = MaterialTheme.typography.bodyLarge)
        Text(
            "${stringResource(insight.nature.label())} · ${stringResource(insight.confidence.label())}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (open) {
            Text(
                insight.explanation(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** The muted kinds, with a way back, and the switch that hides all suggestions. */
@Composable
internal fun InsightsFooter(
    mutedCount: Int,
    onUnmute: () -> Unit,
    onHide: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (mutedCount > 0) {
            Text(
                stringResource(Res.string.insights_muted, mutedCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onUnmute) { Text(stringResource(Res.string.insights_unmute)) }
        }
        Box(Modifier.weight(1f))
        Text(stringResource(Res.string.insights_hide), style = MaterialTheme.typography.labelMedium)
        Switch(checked = true, onCheckedChange = { onHide() }, modifier = Modifier.padding(start = 8.dp))
    }
}
