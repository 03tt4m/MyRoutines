package it.matteopinna.myroutines.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.resources.Res
import it.matteopinna.myroutines.designsystem.resources.danger_zone
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/** Where data is deleted for good: set apart by a border in the error colour. The caller still confirms. */
@Composable
fun DangerZone(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val spacing = AppTheme.spacing
    Column(
        modifier
            .fillMaxWidth()
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.error), MaterialTheme.shapes.medium)
            .padding(spacing.cardPadding),
        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
    ) {
        Text(
            stringResource(Res.string.danger_zone),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.semantics { heading() },
        )
        content()
    }
}
