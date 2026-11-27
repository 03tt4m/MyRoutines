package it.matteopinna.myroutines.designsystem.component

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.core.work.Energy
import it.matteopinna.myroutines.core.work.WorkContext
import it.matteopinna.myroutines.designsystem.resources.Res
import it.matteopinna.myroutines.designsystem.resources.context_computer
import it.matteopinna.myroutines.designsystem.resources.context_gym
import it.matteopinna.myroutines.designsystem.resources.context_home
import it.matteopinna.myroutines.designsystem.resources.context_library
import it.matteopinna.myroutines.designsystem.resources.context_offline
import it.matteopinna.myroutines.designsystem.resources.context_online
import it.matteopinna.myroutines.designsystem.resources.context_phone
import it.matteopinna.myroutines.designsystem.resources.context_university
import it.matteopinna.myroutines.designsystem.resources.energy_high
import it.matteopinna.myroutines.designsystem.resources.energy_low
import it.matteopinna.myroutines.designsystem.resources.energy_medium
import org.jetbrains.compose.resources.stringResource

/** The same words for contexts and energy in the task editor, the task list and the Planner. */
@Composable
fun WorkContext.label(): String =
    stringResource(
        when (this) {
            WorkContext.HOME -> Res.string.context_home
            WorkContext.UNIVERSITY -> Res.string.context_university
            WorkContext.GYM -> Res.string.context_gym
            WorkContext.LIBRARY -> Res.string.context_library
            WorkContext.COMPUTER -> Res.string.context_computer
            WorkContext.PHONE -> Res.string.context_phone
            WorkContext.ONLINE -> Res.string.context_online
            WorkContext.OFFLINE -> Res.string.context_offline
        },
    )

@Composable
fun Energy.label(): String =
    stringResource(
        when (this) {
            Energy.LOW -> Res.string.energy_low
            Energy.MEDIUM -> Res.string.energy_medium
            Energy.HIGH -> Res.string.energy_high
        },
    )
