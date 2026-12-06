package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.link_keyword_add
import it.matteopinna.myroutines.feature.goals.resources.link_keyword_hint
import it.matteopinna.myroutines.feature.goals.resources.link_keyword_label
import org.jetbrains.compose.resources.stringResource

/** A rule link: every task and activity with this word in its title counts for the goal (ADR 0025). */
@Composable
internal fun KeywordField(word: String, onChange: (String) -> Unit, onAdd: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        OutlinedTextField(
            value = word,
            onValueChange = onChange,
            label = { Text(stringResource(Res.string.link_keyword_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Hint(stringResource(Res.string.link_keyword_hint))
        TextButton(onClick = onAdd, enabled = word.isNotBlank()) { Text(stringResource(Res.string.link_keyword_add)) }
    }
}
