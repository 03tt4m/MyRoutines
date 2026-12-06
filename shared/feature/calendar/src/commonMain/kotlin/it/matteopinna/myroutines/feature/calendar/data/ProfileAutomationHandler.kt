package it.matteopinna.myroutines.feature.calendar.data

import it.matteopinna.myroutines.core.automation.AutomationAction
import it.matteopinna.myroutines.core.automation.AutomationActionHandler
import it.matteopinna.myroutines.core.automation.AutomationActionType
import it.matteopinna.myroutines.core.automation.AutomationChoice
import it.matteopinna.myroutines.core.error.Outcome
import it.matteopinna.myroutines.core.time.ZoneProvider
import it.matteopinna.myroutines.core.time.today
import it.matteopinna.myroutines.feature.calendar.domain.PlannerSource
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlin.time.Clock

/** The automation action that sets today's type of day (ADR 0023). */
internal class ProfileAutomationHandler(
    private val planner: PlannerSource,
    private val clock: Clock,
    private val zones: ZoneProvider,
) : AutomationActionHandler {
    override val types = setOf(AutomationActionType.SET_PROFILE)

    override fun choices(type: AutomationActionType): Flow<List<AutomationChoice>> =
        flowOf(if (type == AutomationActionType.SET_PROFILE) PROFILES else emptyList())

    override suspend fun run(action: AutomationAction): Outcome<Unit> {
        planner.setProfile(clock.today(zones.current()), DayProfile.fromStorage(action.targetId))
        return Outcome.Success(Unit)
    }

    private companion object {
        val PROFILES =
            listOf(
                AutomationChoice(DayProfile.NORMAL.name, "Normale"),
                AutomationChoice(DayProfile.STUDY.name, "Studio"),
                AutomationChoice(DayProfile.WORKOUT.name, "Allenamento"),
                AutomationChoice(DayProfile.FREE.name, "Libera"),
                AutomationChoice(DayProfile.RECOVERY.name, "Recupero"),
                AutomationChoice(DayProfile.LOW_TIME.name, "Poco tempo"),
                AutomationChoice(DayProfile.TRAVEL.name, "In viaggio"),
            )
    }
}
