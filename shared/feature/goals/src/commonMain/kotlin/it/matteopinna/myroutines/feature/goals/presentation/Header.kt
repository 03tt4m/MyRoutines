package it.matteopinna.myroutines.feature.goals.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.feature.goals.domain.Goal
import it.matteopinna.myroutines.feature.goals.domain.GoalState
import it.matteopinna.myroutines.feature.goals.resources.Res
import it.matteopinna.myroutines.feature.goals.resources.action_abandon
import it.matteopinna.myroutines.feature.goals.resources.action_archive
import it.matteopinna.myroutines.feature.goals.resources.action_complete
import it.matteopinna.myroutines.feature.goals.resources.action_customize
import it.matteopinna.myroutines.feature.goals.resources.action_delete
import it.matteopinna.myroutines.feature.goals.resources.action_edit
import it.matteopinna.myroutines.feature.goals.resources.action_more
import it.matteopinna.myroutines.feature.goals.resources.action_pause
import it.matteopinna.myroutines.feature.goals.resources.action_reactivate
import it.matteopinna.myroutines.feature.goals.resources.action_resume
import it.matteopinna.myroutines.feature.goals.resources.close
import it.matteopinna.myroutines.feature.goals.resources.history_show
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun Header(
    goal: Goal,
    onClose: () -> Unit,
    onEdit: () -> Unit,
    onAction: (GoalState) -> Unit,
    onCustomize: () -> Unit,
    onDelete: () -> Unit,
    onHistory: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onClose) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.close))
        }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onEdit) {
            Icon(Icons.Rounded.Edit, contentDescription = stringResource(Res.string.action_edit))
        }
        Column {
            IconButton(onClick = { menu = true }) {
                Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(Res.string.action_more))
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                val actions =
                    when (goal.state) {
                        GoalState.ACTIVE -> {
                            listOf(
                                GoalState.PAUSED to Res.string.action_pause,
                                GoalState.COMPLETED to Res.string.action_complete,
                                GoalState.ABANDONED to Res.string.action_abandon,
                                GoalState.ARCHIVED to Res.string.action_archive,
                            )
                        }

                        GoalState.PAUSED -> {
                            listOf(
                                GoalState.ACTIVE to Res.string.action_resume,
                                GoalState.ABANDONED to Res.string.action_abandon,
                                GoalState.ARCHIVED to Res.string.action_archive,
                            )
                        }

                        GoalState.COMPLETED, GoalState.ABANDONED -> {
                            listOf(
                                GoalState.ACTIVE to Res.string.action_reactivate,
                                GoalState.ARCHIVED to Res.string.action_archive,
                            )
                        }

                        GoalState.ARCHIVED -> {
                            listOf(GoalState.ACTIVE to Res.string.action_reactivate)
                        }
                    }
                actions.forEach { (state, label) ->
                    DropdownMenuItem(text = { Text(stringResource(label)) }, onClick = {
                        menu = false
                        onAction(state)
                    })
                }
                DropdownMenuItem(text = { Text(stringResource(Res.string.action_customize)) }, onClick = {
                    menu = false
                    onCustomize()
                })
                DropdownMenuItem(text = { Text(stringResource(Res.string.history_show)) }, onClick = {
                    menu = false
                    onHistory()
                })
                DropdownMenuItem(text = { Text(stringResource(Res.string.action_delete)) }, onClick = {
                    menu = false
                    onDelete()
                })
            }
        }
    }
}
