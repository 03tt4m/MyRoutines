package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.check_bonus
import it.matteopinna.myroutines.feature.goals.resources.check_ideal
import it.matteopinna.myroutines.feature.goals.resources.check_maximum
import it.matteopinna.myroutines.feature.goals.resources.check_minimum
import it.matteopinna.myroutines.feature.goals.resources.check_target
import it.matteopinna.myroutines.feature.goals.resources.check_unreadable
import org.jetbrains.compose.resources.StringResource

internal fun LevelsProblem.message(): StringResource =
    when (this) {
        LevelsProblem.UNREADABLE -> Res.string.check_unreadable
        LevelsProblem.TARGET -> Res.string.check_target
        LevelsProblem.MINIMUM -> Res.string.check_minimum
        LevelsProblem.IDEAL -> Res.string.check_ideal
        LevelsProblem.BONUS -> Res.string.check_bonus
        LevelsProblem.MAXIMUM -> Res.string.check_maximum
    }

/** A mistake shown next to the fields while typing. */
@Composable
internal fun ProblemText(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
}
