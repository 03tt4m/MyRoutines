package it.matteopinna.myroutines.automation.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.automation.domain.AutomationTrigger
import it.matteopinna.myroutines.automation.resources.Res
import it.matteopinna.myroutines.automation.resources.automation_event_word
import it.matteopinna.myroutines.automation.resources.automation_place_hint
import it.matteopinna.myroutines.core.i18n.AppLanguage
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun EventWord(trigger: AutomationTrigger, onChange: (AutomationTrigger) -> Unit) {
    OutlinedTextField(
        value = trigger.targetId,
        onValueChange = { onChange(trigger.copy(targetId = it)) },
        label = { Text(stringResource(Res.string.automation_event_word)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlaceChoice(trigger: AutomationTrigger, onChange: (AutomationTrigger) -> Unit) {
    val language = AppLanguage.current()
    FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        WorkContext.entries.forEach { place ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = trigger.targetId == place.name,
                onClick = { onChange(trigger.copy(targetId = place.name)) },
                label = { Text(place.nameIn(language)) },
            )
        }
    }
    Hint(stringResource(Res.string.automation_place_hint))
}

private fun WorkContext.nameIn(language: AppLanguage): String =
    when (this) {
        WorkContext.HOME -> language.pick("Casa", "Home", "Casa")
        WorkContext.UNIVERSITY -> language.pick("Università", "University", "Universidad")
        WorkContext.GYM -> language.pick("Palestra", "Gym", "Gimnasio")
        WorkContext.LIBRARY -> language.pick("Biblioteca", "Library", "Biblioteca")
        WorkContext.COMPUTER -> language.pick("Computer", "Computer", "Ordenador")
        WorkContext.PHONE -> language.pick("Telefono", "Phone", "Teléfono")
        WorkContext.ONLINE -> language.pick("Online", "Online", "En línea")
        WorkContext.OFFLINE -> language.pick("Offline", "Offline", "Sin conexión")
    }
