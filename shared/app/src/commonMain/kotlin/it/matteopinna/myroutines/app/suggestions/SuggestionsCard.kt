package it.matteopinna.myroutines.app.suggestions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.suggestion_hide
import it.matteopinna.myroutines.app.resources.suggestion_no
import it.matteopinna.myroutines.app.resources.suggestion_planner
import it.matteopinna.myroutines.app.resources.suggestion_title
import it.matteopinna.myroutines.app.resources.suggestion_yes
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** At the top of the Settings; absent when there is nothing to suggest. */
@Composable
internal fun SuggestionsCard() {
    val source = koinInject<SuggestionSource>()
    val scope = rememberCoroutineScope()
    var answered by remember { mutableStateOf(0) }
    val suggestions by produceState(emptyList<SettingSuggestion>(), source, answered) { value = source.current() }
    if (suggestions.isEmpty()) return
    SectionHeader(stringResource(Res.string.suggestion_title))
    suggestions.forEach { suggestion ->
        SectionCard {
            Hint(
                when (suggestion) {
                    SettingSuggestion.AssistedPlanner -> {
                        stringResource(Res.string.suggestion_planner)
                    }

                    is SettingSuggestion.HideArea -> {
                        val area =
                            stringResource(
                                suggestion.feature.destinations
                                    .first()
                                    .label,
                            )
                        stringResource(Res.string.suggestion_hide, area)
                    }
                },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                Button(onClick = {
                    scope.launch {
                        source.accept(suggestion)
                        answered++
                    }
                }) { Text(stringResource(Res.string.suggestion_yes)) }
                TextButton(onClick = {
                    scope.launch {
                        source.dismiss(suggestion)
                        answered++
                    }
                }) { Text(stringResource(Res.string.suggestion_no)) }
            }
        }
    }
}
