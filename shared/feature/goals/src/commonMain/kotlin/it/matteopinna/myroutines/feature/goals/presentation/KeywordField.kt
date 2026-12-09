package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.goals.domain.LinkType
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.link_category
import it.matteopinna.myroutines.feature.goals.resources.link_keyword
import it.matteopinna.myroutines.feature.goals.resources.link_keyword_add
import it.matteopinna.myroutines.feature.goals.resources.link_keyword_hint
import it.matteopinna.myroutines.feature.goals.resources.link_keyword_label
import it.matteopinna.myroutines.feature.goals.resources.link_project
import it.matteopinna.myroutines.feature.goals.resources.link_routine
import it.matteopinna.myroutines.feature.goals.resources.link_tag
import it.matteopinna.myroutines.feature.goals.resources.link_tag_add
import it.matteopinna.myroutines.feature.goals.resources.link_tag_label
import it.matteopinna.myroutines.feature.goals.resources.link_task
import it.matteopinna.myroutines.feature.goals.resources.link_template
import org.jetbrains.compose.resources.StringResource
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

/** Tags can be made here, so linking one does not need another screen. */
@Composable
internal fun NewTagField(onAdd: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text(stringResource(Res.string.link_tag_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    TextButton(onClick = { onAdd(name.trim()) }, enabled = name.isNotBlank()) {
        Text(stringResource(Res.string.link_tag_add))
    }
}

fun LinkType.label(): StringResource =
    when (this) {
        LinkType.PROJECT -> Res.string.link_project
        LinkType.TASK -> Res.string.link_task
        LinkType.ROUTINE -> Res.string.link_routine
        LinkType.CATEGORY -> Res.string.link_category
        LinkType.TAG -> Res.string.link_tag
        LinkType.KEYWORD -> Res.string.link_keyword
        LinkType.TEMPLATE -> Res.string.link_template
    }
