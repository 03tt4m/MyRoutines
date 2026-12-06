package it.matteopinna.myroutines.feature.tasks.presentation.templates

import it.matteopinna.myroutines.feature.tasks.domain.ItemTemplate

/** The task templates a list can create from, and what to do with the one picked. */
internal class TemplateMenu(
    val templates: List<ItemTemplate>,
    val onUse: (ItemTemplate) -> Unit,
)
