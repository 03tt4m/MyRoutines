package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.goals.domain.LinkOption
import it.matteopinna.myroutines.feature.goals.domain.LinkType
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.cancel
import it.matteopinna.myroutines.feature.goals.resources.confirm
import it.matteopinna.myroutines.feature.goals.resources.delete
import it.matteopinna.myroutines.feature.goals.resources.delete_text
import it.matteopinna.myroutines.feature.goals.resources.delete_title
import it.matteopinna.myroutines.feature.goals.resources.editor_reason
import it.matteopinna.myroutines.feature.goals.resources.link_choose
import it.matteopinna.myroutines.feature.goals.resources.link_options_empty
import it.matteopinna.myroutines.feature.goals.resources.proposal_lower_text
import it.matteopinna.myroutines.feature.goals.resources.proposal_lower_title
import it.matteopinna.myroutines.feature.goals.resources.proposal_move_text
import it.matteopinna.myroutines.feature.goals.resources.proposal_move_title
import it.matteopinna.myroutines.feature.goals.resources.state_reason_hint
import it.matteopinna.myroutines.feature.goals.resources.state_reason_title
import org.jetbrains.compose.resources.stringResource

@Composable
private fun ReasonField(value: String, label: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Abandoning or archiving: the reason is optional (spec C7). */
@Composable
internal fun ReasonDialog(title: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                Text(stringResource(Res.string.state_reason_title))
                ReasonField(reason, stringResource(Res.string.state_reason_hint)) { reason = it }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(reason) }) { Text(stringResource(Res.string.confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

/** Confirms a proposal: a lower target ([lower]) or a new deadline ([move]). Nothing changes without it. */
@Composable
internal fun ProposalDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    lower: String? = null,
    move: String? = null,
) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (lower !=
                        null
                    ) {
                        Res.string.proposal_lower_title
                    } else {
                        Res.string.proposal_move_title
                    },
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                Text(
                    if (lower != null) {
                        stringResource(Res.string.proposal_lower_text, lower)
                    } else {
                        stringResource(Res.string.proposal_move_text, move.orEmpty())
                    },
                )
                ReasonField(reason, stringResource(Res.string.editor_reason)) { reason = it }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(reason) }) { Text(stringResource(Res.string.confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Composable
internal fun DeleteDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.delete_title)) },
        text = { Text(stringResource(Res.string.delete_text)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(Res.string.delete)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

/** Picks what to link: first the type, then the item. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LinkDialog(
    options: List<LinkOption>,
    onDismiss: () -> Unit,
    onPick: (LinkOption) -> Unit,
    onKeyword: (String) -> Unit = {},
    onNewTag: (String) -> Unit = {},
) {
    var type by remember { mutableStateOf(LinkType.PROJECT) }
    var word by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.link_choose)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
                    LinkType.entries.forEach { entry ->
                        FilterChip(
                            shape = MaterialTheme.shapes.small,
                            selected = type == entry,
                            onClick = { type = entry },
                            label = { Text(stringResource(entry.label())) },
                        )
                    }
                }
                val shown = options.filter { it.type == type }
                if (type == LinkType.KEYWORD) {
                    KeywordField(word, { word = it }, onAdd = { onKeyword(word.trim()) })
                } else if (shown.isEmpty()) {
                    Hint(stringResource(Res.string.link_options_empty))
                } else {
                    LazyColumn(Modifier.heightIn(max = 320.dp)) {
                        items(shown, key = { it.type.name + it.id }) { option ->
                            Text(
                                option.title,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable(role = Role.Button) { onPick(option) }
                                        .padding(vertical = 12.dp),
                            )
                        }
                    }
                }
                if (type == LinkType.TAG) NewTagField(onNewTag)
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}
