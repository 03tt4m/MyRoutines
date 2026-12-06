package it.matteopinna.myroutines.designsystem.component

import it.matteopinna.myroutines.core.layout.SectionLayout

/** A ready-made layout the user can pick with one tap. */
class LayoutPreset<T : Enum<T>>(
    val label: String,
    val layout: SectionLayout<T>,
)
