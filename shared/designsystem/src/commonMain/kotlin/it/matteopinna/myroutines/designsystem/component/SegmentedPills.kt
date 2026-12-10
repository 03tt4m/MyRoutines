package it.matteopinna.myroutines.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/**
 * The segmented switch of the mockups: a tonal track with 4 dp padding, the chosen option on the Menta container.
 * Options are plain labels; [selected] is the index of the chosen one.
 */
@Composable
fun SegmentedPills(
    options: List<String>,
    selected: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    /** True shares the whole width among the options, as in the editor cards. */
    stretch: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier.clip(MaterialTheme.shapes.small).background(colors.surfaceContainerHighest).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { index, label ->
            val on = index == selected
            Box(
                (if (stretch) Modifier.weight(1f) else Modifier)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(if (on) colors.primaryContainer else colors.surfaceContainerHighest)
                    .selectable(selected = on, role = Role.RadioButton, onClick = { onSelected(index) })
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    color = if (on) colors.onPrimaryContainer else colors.onSurfaceVariant,
                )
            }
        }
    }
}
