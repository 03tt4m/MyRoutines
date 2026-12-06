package it.matteopinna.myroutines.feature.timer.platform

import it.matteopinna.myroutines.feature.timer.domain.PlanPosition
import it.matteopinna.myroutines.feature.timer.domain.SoundProfile
import it.matteopinna.myroutines.feature.timer.domain.TimerKind

/**
 * What an alarm asks the surface to say. [phase] is where a plan is when the alarm rings: set while it
 * still runs (a change of phase), null or finished at its end. [rounds] is the plan's, for the last alert.
 */
data class TimerAlertRequest(
    val kind: TimerKind,
    val title: String,
    val targetMinutes: Long,
    val sound: SoundProfile,
    val rounds: Int,
    val phase: PlanPosition?,
)
