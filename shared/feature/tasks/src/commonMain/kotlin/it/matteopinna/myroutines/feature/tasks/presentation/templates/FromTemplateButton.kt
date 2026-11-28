package it.matteopinna.myroutines.feature.tasks.presentation.templates

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.feature.tasks.domain.ItemTemplate
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.template_from
import org.jetbrains.compose.resources.stringResource

/** The task templates a list can create from, and what to do with the one picked. */
internal class TemplateMenu(
    val templates: List<ItemTemplate>,
    val onUse: (ItemTemplate) -> Unit,
)

/** "Da modello" with the list of task templates; nothing when there are none. */
@Composable
internal fun FromTemplateButton(menu: TemplateMenu) {
    if (menu.templates.isEmpty()) return
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { open = true }) { Text(stringResource(Res.string.template_from)) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            menu.templates.forEach { template ->
                DropdownMenuItem(
                    text = {
                        val summary = summaryText(template.summary)
                        if (summary.isEmpty()) {
                            Text(template.name)
                        } else {
                            Column {
                                Text(template.name)
                                Text(
                                    summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    onClick = {
                        open = false
                        menu.onUse(template)
                    },
                )
            }
        }
    }
}
