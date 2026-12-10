package it.matteopinna.myroutines.sync.presentation

import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.sync.calendar.CopyRulePreferences
import it.matteopinna.myroutines.sync.calendar.CopySettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** The copy choices as stored in the settings; they are the same on every device. */
internal fun KeyValueStore.observeCopyChoices(): Flow<Choices> =
    combine(
        combine(
            observe(CopySettings.CALENDAR),
            observe(CopySettings.BLOCKS),
            observe(CopySettings.ROUTINES),
        ) { calendar, blocks, routines -> CopyChoices(calendar, blocks, routines) },
        combine(
            observe(CopySettings.RULES),
            observe(CopySettings.ORDER),
            observe(CopySettings.TIMEOUT_HOURS),
            observe(CopySettings.CLEANUP),
        ) { rules, order, hours, cleanup -> DeviceChoices(rules, order, hours, cleanup) },
    ) { copy, device ->
        Choices(
            copy.calendar.orEmpty(),
            copy.blocks == "1",
            copy.routines == "1",
            CopyRulePreferences.decode(device.rules),
            device.order
                .orEmpty()
                .split(',')
                .filter { it.isNotBlank() },
            device.hours?.toIntOrNull() ?: CopySettings.DEFAULT_TIMEOUT_HOURS,
            device.cleanup == "1",
        )
    }

internal data class Choices(
    val calendar: String,
    val blocks: Boolean,
    val routines: Boolean,
    val rules: CopyRulePreferences,
    val order: List<String>,
    val timeoutHours: Int,
    val cleanup: Boolean,
    val categories: List<CopyRuleCategory> = emptyList(),
    val projects: List<CopyRuleProject> = emptyList(),
    val categoryCalendars: Map<String, String> = emptyMap(),
    val travelCalendar: String = "",
    val travelColor: String = "",
)

internal data class CopyChoices(
    val calendar: String?,
    val blocks: String?,
    val routines: String?,
)

internal data class DeviceChoices(
    val rules: String?,
    val order: String?,
    val hours: String?,
    val cleanup: String?,
)

internal data class RuleOptions(
    val categories: List<CopyRuleCategory>,
    val projects: List<CopyRuleProject>,
)
