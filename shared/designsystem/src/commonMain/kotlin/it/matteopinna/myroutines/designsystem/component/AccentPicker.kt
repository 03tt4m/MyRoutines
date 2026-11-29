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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.resources.Res
import it.matteopinna.myroutines.designsystem.resources.accent_amber
import it.matteopinna.myroutines.designsystem.resources.accent_blue
import it.matteopinna.myroutines.designsystem.resources.accent_brown
import it.matteopinna.myroutines.designsystem.resources.accent_green
import it.matteopinna.myroutines.designsystem.resources.accent_mint
import it.matteopinna.myroutines.designsystem.resources.accent_red
import it.matteopinna.myroutines.designsystem.resources.accent_slate
import it.matteopinna.myroutines.designsystem.resources.accent_teal
import it.matteopinna.myroutines.designsystem.theme.Accent
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Picks the app's single accent. Each swatch is a 48 dp target with its colour name for screen readers
 * (spec §11 accessibility: touch targets, screen reader).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccentPicker(
    title: String,
    choices: List<Accent>,
    selected: Accent,
    onSelected: (Accent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
            choices.forEach { accent ->
                val name = stringResource(accent.label())
                val isSelected = accent == selected
                Box(
                    Modifier
                        .size(TARGET)
                        .selectable(selected = isSelected, role = Role.RadioButton) { onSelected(accent) }
                        .semantics { contentDescription = name },
                    contentAlignment = Alignment.Center,
                ) {
                    val ring =
                        if (isSelected) {
                            Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                        } else {
                            Modifier
                        }
                    Box(
                        Modifier
                            .size(SWATCH)
                            .clip(CircleShape)
                            .background(accent.color)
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

private val TARGET = 48.dp
private val SWATCH = 32.dp

private fun Accent.label(): StringResource =
    when (this) {
        Accent.MINT -> Res.string.accent_mint
        Accent.BLUE -> Res.string.accent_blue
        Accent.GREEN -> Res.string.accent_green
        Accent.RED -> Res.string.accent_red
        Accent.BROWN -> Res.string.accent_brown
        Accent.AMBER -> Res.string.accent_amber
        Accent.TEAL -> Res.string.accent_teal
        Accent.SLATE -> Res.string.accent_slate
    }
