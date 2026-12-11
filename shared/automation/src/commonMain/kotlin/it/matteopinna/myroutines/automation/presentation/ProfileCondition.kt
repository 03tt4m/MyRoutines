package it.matteopinna.myroutines.automation.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.core.i18n.AppLanguage
import it.matteopinna.myroutines.core.routine.RoutineTriggerProfiles
import it.matteopinna.myroutines.core.rule.RuleCondition
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.theme.AppTheme

private val PROFILE_NAMES: Map<String, String>
    get() {
        val language = AppLanguage.current()
        return mapOf(
            "NORMAL" to language.pick("Normale", "Normal", "Normal"),
            "STUDY" to language.pick("Studio", "Study", "Estudio"),
            "WORKOUT" to language.pick("Allenamento", "Workout", "Entrenamiento"),
            "FREE" to language.pick("Libera", "Day off", "Libre"),
            "RECOVERY" to language.pick("Recupero", "Recovery", "Recuperación"),
            "LOW_TIME" to language.pick("Poco tempo", "Short on time", "Poco tiempo"),
            "TRAVEL" to language.pick("In viaggio", "Travelling", "De viaje"),
        )
    }

/** The types of day of an old rule. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProfileCondition(condition: RuleCondition.ProfileIs, onChange: (RuleCondition) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        RoutineTriggerProfiles.ALL.forEach { name ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = name in condition.profiles,
                onClick = {
                    val profiles = condition.profiles
                    onChange(condition.copy(profiles = if (name in profiles) profiles - name else profiles + name))
                },
                label = { Text(PROFILE_NAMES[name] ?: name) },
            )
        }
    }
}
