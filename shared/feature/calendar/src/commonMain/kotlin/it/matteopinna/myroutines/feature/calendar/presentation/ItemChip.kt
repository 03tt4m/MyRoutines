package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem

/** A one-line item, used for all-day items and in month cells. Narrow cells have no room for a check box. */
@Composable
internal fun ItemChip(item: CalendarItem, onClick: (CalendarItem) -> Unit, modifier: Modifier = Modifier) {
    val colors = item.colors()
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraSmall)
            .background(colors.container)
            .clickable(role = Role.Button) { onClick(item) }
            .calendarBar(item),
    ) {
        val room = maxWidth >= CHECK_FROM
        Row(
            Modifier.padding(start = 4.dp + item.barPadding, end = 4.dp, top = 1.dp, bottom = 1.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (room) TaskCheckBox(item.checkTaskId, item.done, color = colors.content, touch = 18.dp)
            Text(
                item.displayTitle(),
                style = MaterialTheme.typography.labelSmall,
                color = colors.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textDecoration = if (item.isStruck()) TextDecoration.LineThrough else null,
            )
        }
    }
}

/** From this width a chip or a block has room for the check box and some of the title. */
internal val CHECK_FROM = 72.dp
