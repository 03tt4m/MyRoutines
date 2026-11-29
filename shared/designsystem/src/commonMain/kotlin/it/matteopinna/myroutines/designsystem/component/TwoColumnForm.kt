package it.matteopinna.myroutines.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.theme.AppTheme

/**
 * The style guide's "modulo su due colonne": on a wide window the fields used every time on the left, the
 * occasional ones and the context on the right; on a narrow one the same blocks in one column, in order.
 */
@Composable
fun TwoColumnForm(
    modifier: Modifier = Modifier,
    primary: @Composable ColumnScope.() -> Unit,
    secondary: @Composable ColumnScope.() -> Unit,
) {
    val spacing = AppTheme.spacing
    BoxWithConstraints(modifier.fillMaxWidth()) {
        if (LayoutWidths.isWide(maxWidth)) {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sectionGap), verticalAlignment = Alignment.Top) {
                Column(
                    Modifier.weight(1f).widthIn(max = LayoutWidths.contentMax),
                    verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
                    content = primary,
                )
                Column(
                    Modifier.weight(0.8f).widthIn(max = LayoutWidths.sideMax),
                    verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
                    content = secondary,
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.cardGap)) {
                primary()
                secondary()
            }
        }
    }
}
