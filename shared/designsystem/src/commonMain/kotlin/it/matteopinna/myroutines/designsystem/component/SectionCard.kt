package it.matteopinna.myroutines.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.matteopinna.myroutines.designsystem.theme.AppTheme

/**
 * Standard card for a group of rows: tonal layer with a hairline border, no shadow (style guide
 * "Elevation & Depth"), 14 dp corners, rows spaced by the card gap.
 */
@Composable
fun SectionCard(title: String? = null, content: @Composable () -> Unit) {
    val spacing = AppTheme.spacing
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(spacing.cardPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
        ) {
            if (title != null) CardTitle(title)
            content()
        }
    }
}

/** Title of a card that groups the fields of one subject, as in the mockups. */
@Composable
fun CardTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, lineHeight = 24.sp))
}
