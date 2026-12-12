package it.matteopinna.myroutines.sync.presentation

import it.matteopinna.myroutines.sync.calendar.CopySettings

/** A device and its current status in automatic Calendar copy election. */
data class CopyDeviceRow(
    val id: String,
    val name: String,
    val platform: String,
    val isThis: Boolean,
    val ready: Boolean,
    val seenAt: Long,
    val copying: Boolean,
    val late: Boolean,
    val excluded: Boolean = false,
    val tasksReady: Boolean = false,
)

data class CopyRuleCategory(
    val id: String,
    val name: String,
)

data class CopyRuleProject(
    val id: String,
    val name: String,
    val categoryName: String?,
)

/** The shared copy choices plus the devices in their order. */
data class CopyState(
    val calendarId: String = "",
    val taskCalendarId: String = "",
    val blocks: Boolean = false,
    val routines: Boolean = false,
    val travelCalendarId: String = "",
    val travelColorId: String = "",
    val categories: List<CopyRuleCategory> = emptyList(),
    val projects: List<CopyRuleProject> = emptyList(),
    val categoryRules: Map<String, Boolean> = emptyMap(),
    val projectRules: Map<String, Boolean> = emptyMap(),
    val categoryCalendars: Map<String, String> = emptyMap(),
    val timeoutHours: Int = CopySettings.DEFAULT_TIMEOUT_HOURS,
    val cleaning: Boolean = false,
    val devices: List<CopyDeviceRow> = emptyList(),
    val copies: Long = 0,
)
