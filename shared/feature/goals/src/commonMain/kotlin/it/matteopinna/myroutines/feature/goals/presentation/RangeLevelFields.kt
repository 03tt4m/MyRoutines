package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.goals.domain.GoalKind
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.editor_levels_hint
import it.matteopinna.myroutines.feature.goals.resources.level_bonus
import it.matteopinna.myroutines.feature.goals.resources.level_ideal
import it.matteopinna.myroutines.feature.goals.resources.level_maximum
import it.matteopinna.myroutines.feature.goals.resources.level_minimum
import it.matteopinna.myroutines.feature.goals.resources.level_target
import org.jetbrains.compose.resources.stringResource

/** Minimum, target, ideal, bonus and maximum, as typed. */
@Composable
internal fun RangeLevelFields(
    form: GoalForm,
    suffix: String,
    onChange: ((GoalForm) -> GoalForm) -> Unit,
) {
    // The decimal keyboard of a phone has no colon.
    val keyboard = if (form.kind == GoalKind.TIME) KeyboardType.Text else KeyboardType.Decimal
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        LevelField(
            stringResource(Res.string.level_minimum),
            form.minimum,
            suffix,
            Modifier.weight(1f),
            keyboard,
        ) { text ->
            onChange { it.copy(minimum = text) }
        }
        LevelField(
            stringResource(Res.string.level_target),
            form.target,
            suffix,
            Modifier.weight(1f),
            keyboard,
        ) { text ->
            onChange { it.copy(target = text) }
        }
        LevelField(
            stringResource(Res.string.level_ideal),
            form.ideal,
            suffix,
            Modifier.weight(1f),
            keyboard,
        ) { text ->
            onChange { it.copy(ideal = text) }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        LevelField(stringResource(Res.string.level_bonus), form.bonus, suffix, Modifier.weight(1f), keyboard) { text ->
            onChange { it.copy(bonus = text) }
        }
        LevelField(
            stringResource(Res.string.level_maximum),
            form.maximum,
            suffix,
            Modifier.weight(1f),
            keyboard,
        ) { text ->
            onChange { it.copy(maximum = text) }
        }
    }
    Hint(stringResource(Res.string.editor_levels_hint))
}
