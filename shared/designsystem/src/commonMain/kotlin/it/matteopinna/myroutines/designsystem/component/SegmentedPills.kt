package it.matteopinna.myroutines.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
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
    Layout(
        content = {
            options.forEachIndexed { index, label ->
                val on = index == selected
                Box(
                    Modifier
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(if (on) colors.primaryContainer else colors.surfaceContainerHighest)
                        .selectable(selected = on, role = Role.RadioButton, onClick = { onSelected(index) })
                        .padding(horizontal = 2.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (on) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    )
                }
            }
        },
        modifier = modifier.clip(MaterialTheme.shapes.small).background(colors.surfaceContainerHighest).padding(4.dp),
    ) { measurables, constraints ->
        val gap = 4.dp.roundToPx()
        val rows =
            pillRows(
                minimums = measurables.map { it.maxIntrinsicWidth(Constraints.Infinity) },
                padding = PILL_ROOM.roundToPx(),
                gap = gap,
                available = constraints.maxWidth,
                stretch = stretch && constraints.hasBoundedWidth,
            )
        val widths = rows.flatten()
        val placed = measurables.mapIndexed { index, item -> item.measure(Constraints.fixedWidth(widths[index])) }
        val width = rows.maxOfOrNull { it.sum() + gap * (it.size - 1) } ?: 0
        val rowHeight = placed.maxOfOrNull { it.height } ?: 0
        val height = rowHeight * rows.size + gap * (rows.size - 1).coerceAtLeast(0)
        layout(constraints.constrainWidth(width), constraints.constrainHeight(height)) {
            var next = 0
            rows.forEachIndexed { line, row ->
                var x = 0
                row.forEach { itemWidth ->
                    placed[next++].placeRelative(x, line * (rowHeight + gap))
                    x += itemWidth + gap
                }
            }
        }
    }
}

/** What a label has around it, besides its own 2 dp a side, when there is room. */
private val PILL_ROOM = 20.dp
