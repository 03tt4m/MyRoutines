package it.matteopinna.myroutines.sync.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.sync.calendar.CalendarCoordinator
import it.matteopinna.myroutines.sync.calendar.CategoryCalendars
import it.matteopinna.myroutines.sync.calendar.CopyRulePreferences
import it.matteopinna.myroutines.sync.calendar.CopySettings
import it.matteopinna.myroutines.sync.calendar.GoogleCopyOverview
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock

/** Settings, Google Calendar, "Copia su Google" (ADR 0008, step 22e). The choices are the same on every device. */
class GoogleCopyViewModel(
    overview: GoogleCopyOverview,
    private val settings: KeyValueStore,
    private val outbox: SyncOutbox,
    private val coordinator: CalendarCoordinator,
    private val clock: Clock,
) : ViewModel() {
    private val copyRulesMutex = Mutex()

    private val ruleOptions =
        combine(overview.categories(), overview.projects()) { categories, projects ->
            val categoryNames = categories.associate { it.id to it.name }
            RuleOptions(
                categories.map { CopyRuleCategory(it.id, it.name) },
                projects.map { CopyRuleProject(it.id, it.name, it.category_id?.let(categoryNames::get)) },
            )
        }

    private val choicesWithRules =
        combine(
            settings.observeCopyChoices(),
            ruleOptions,
            settings.observe(CopySettings.CATEGORY_CALENDARS),
        ) { choice, options, calendars ->
            choice.copy(
                categories = options.categories,
                projects = options.projects,
                categoryCalendars = CategoryCalendars.decode(calendars),
            )
        }

    private val choicesWithTrips =
        combine(
            choicesWithRules,
            settings.observe(CopySettings.TRAVEL_CALENDAR),
            settings.observe(CopySettings.TRAVEL_COLOR),
        ) { choice, calendar, color ->
            choice.copy(travelCalendar = calendar.orEmpty(), travelColor = color.orEmpty())
        }

    val state: StateFlow<CopyState> =
        combine(choicesWithTrips, overview.devices(), overview.liveCopies()) { choice, devices, copies ->
            copyState(choice, devices, copies, clock.now().toEpochMilliseconds(), outbox.deviceId())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), CopyState())

    /** Empty [googleId] turns the copy off; the copies already on Google stay. */
    fun setCalendar(googleId: String) =
        change {
            settings.put(CopySettings.CALENDAR, googleId)
            if (googleId.isNotBlank()) settings.put(CopySettings.CLEANUP, "")
        }

    fun setBlocks(on: Boolean) = change { settings.put(CopySettings.BLOCKS, if (on) "1" else "") }

    /** Empty [googleId]: the trips go where the rest goes. */
    fun setTravelCalendar(googleId: String) = change { settings.put(CopySettings.TRAVEL_CALENDAR, googleId) }

    /** Empty [colorId]: the calendar's colour. */
    fun setTravelColor(colorId: String) = change { settings.put(CopySettings.TRAVEL_COLOR, colorId) }

    fun setRoutines(on: Boolean) = change { settings.put(CopySettings.ROUTINES, if (on) "1" else "") }

    fun setCategoryRule(categoryId: String, copy: Boolean?) =
        updateCopyRules { rules ->
            val categories = rules.categories.toMutableMap()
            if (copy == null) categories.remove(categoryId) else categories[categoryId] = copy
            rules.copy(categories = categories)
        }

    fun setProjectRule(projectId: String, copy: Boolean?) =
        updateCopyRules { rules ->
            val projects = rules.projects.toMutableMap()
            if (copy == null) projects.remove(projectId) else projects[projectId] = copy
            rules.copy(projects = projects)
        }

    /** Null puts the category back on the default calendar. */
    fun setCategoryCalendar(categoryId: String, calendarId: String?) =
        change {
            copyRulesMutex.withLock {
                val map =
                    CategoryCalendars
                        .decode(settings.observe(CopySettings.CATEGORY_CALENDARS).first())
                        .toMutableMap()
                if (calendarId == null) map.remove(categoryId) else map[categoryId] = calendarId
                settings.put(CopySettings.CATEGORY_CALENDARS, CategoryCalendars.encode(map))
            }
        }

    fun setTimeout(hours: Int) = change { settings.put(CopySettings.TIMEOUT_HOURS, hours.toString()) }

    /** Moves a device one place up or down in the order; the first one is the primary. */
    fun move(id: String, up: Boolean) =
        change {
            val order =
                state.value.devices
                    .map { it.id }
                    .toMutableList()
            val from = order.indexOf(id)
            val to = if (up) from - 1 else from + 1
            if (from < 0 || to !in order.indices) return@change
            order.add(to, order.removeAt(from))
            settings.put(CopySettings.ORDER, order.joinToString(","))
        }

    /** Turns the copy off and removes from Google what was copied. */
    fun removeCopies() =
        change {
            settings.put(CopySettings.CALENDAR, "")
            settings.put(CopySettings.TASK_CALENDAR, "")
            settings.put(CopySettings.CLEANUP, "1")
        }

    private fun change(action: suspend () -> Unit) {
        viewModelScope.launch {
            action()
            coordinator.request()
        }
    }

    private fun updateCopyRules(update: (CopyRulePreferences) -> CopyRulePreferences) =
        change {
            copyRulesMutex.withLock {
                val rules = CopyRulePreferences.decode(settings.observe(CopySettings.RULES).first())
                settings.put(CopySettings.RULES, update(rules).encode())
            }
        }

    private companion object {
        const val STOP_MS = 5_000L
    }
}
