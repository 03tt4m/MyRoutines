package it.matteopinna.myroutines.feature.timer.presentation

import it.matteopinna.myroutines.feature.timer.domain.Activity
import it.matteopinna.myroutines.feature.timer.domain.TimerPreset

/** Which ledger entry the dialog is editing; null id means a new manual entry. */
internal data class Editing(
    val activity: Activity?,
)

/** Which preset the dialog is editing; null preset means a new one, an interval one when [newPlan]. */
internal data class PresetEditing(
    val preset: TimerPreset?,
    val newPlan: Boolean = false,
)
