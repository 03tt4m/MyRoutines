package it.matteopinna.myroutines.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.resources.Res
import it.matteopinna.myroutines.designsystem.resources.label_color_name
import it.matteopinna.myroutines.designsystem.theme.LABEL_COLOR_COUNT
import it.matteopinna.myroutines.designsystem.theme.labelColor
import org.jetbrains.compose.resources.stringResource

/** A coloured dot, the visual mark of a category, tag, project or event. */
@Composable
fun ColorDot(color: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(10.dp).clip(CircleShape).background(color))
}

/** The palette shared with categories, tags, projects, events and charts. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LabelColorPicker(title: String, selected: Int, onSelected: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        FlowRow {
            repeat(LABEL_COLOR_COUNT) { index ->
                val isSelected = index == selected
                val ring =
                    if (isSelected) {
                        Modifier.border(
                            3.dp,
                            MaterialTheme.colorScheme.onSurface,
                            CircleShape,
                        )
                    } else {
                        Modifier
                    }
                val name = stringResource(Res.string.label_color_name, index + 1)
                Box(
                    Modifier
                        .size(48.dp)
                        .selectable(selected = isSelected, role = Role.RadioButton) { onSelected(index) }
                        .semantics { contentDescription = name },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(labelColor(index))
                            .then(ring),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.surface,
                            )
                        }
                    }
                }
            }
        }
    }
}
