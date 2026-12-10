package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_rest_title
import org.jetbrains.compose.resources.stringResource

/** The name of a stretch of rest, at its top. */
@Composable
internal fun RestLabel(range: IntRange) {
    Text(
        stringResource(Res.string.planner_rest_title),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.offset(y = minutesToDp(range.first)).padding(horizontal = 8.dp, vertical = 4.dp),
    )
}
