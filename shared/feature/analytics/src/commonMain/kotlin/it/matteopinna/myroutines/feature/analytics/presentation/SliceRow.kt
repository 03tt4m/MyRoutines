package it.matteopinna.myroutines.feature.analytics.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.designsystem.theme.labelColor
import it.matteopinna.myroutines.feature.analytics.domain.Level
import it.matteopinna.myroutines.feature.analytics.domain.Slice
import it.matteopinna.myroutines.feature.analytics.resources.Res
import it.matteopinna.myroutines.feature.analytics.resources.breakdown_no_category
import it.matteopinna.myroutines.feature.analytics.resources.breakdown_no_project
import it.matteopinna.myroutines.feature.analytics.resources.breakdown_sessions
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SliceRow(slice: Slice, level: Level, onClick: () -> Unit) {
    val color = slice.color?.let { labelColor(it) } ?: MaterialTheme.colorScheme.outline
    val name =
        slice.name
            ?: stringResource(
                if (level ==
                    Level.CATEGORY
                ) {
                    Res.string.breakdown_no_category
                } else {
                    Res.string.breakdown_no_project
                },
            )
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .then(
                if (level ==
                    Level.SESSION
                ) {
                    Modifier
                } else {
                    Modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick)
                },
            ).padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        ) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(color))
            Text(
                name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            val detail =
                if (level == Level.SESSION) {
                    slice.activity
                        ?.start
                        ?.date
                        ?.shortLabel()
                        .orEmpty()
                } else {
                    stringResource(Res.string.breakdown_sessions, slice.sessions)
                }
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "${durationText(slice.durationMs)} · ${slice.sharePercent}%",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        ShareBar(slice.sharePercent / 100f, color)
    }
}

// --- Focus, plan, routines, reviews ------------------------------------------------------------------------
