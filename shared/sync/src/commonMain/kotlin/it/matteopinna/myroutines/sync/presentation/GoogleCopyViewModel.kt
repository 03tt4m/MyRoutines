package it.matteopinna.myroutines.sync.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import it.matteopinna.myroutines.core.coroutines.AppDispatchers
import it.matteopinna.myroutines.core.storage.KeyValueStore
import it.matteopinna.myroutines.database.MyRoutinesDatabase
import it.matteopinna.myroutines.database.SyncOutbox
import it.matteopinna.myroutines.sync.calendar.CalendarCoordinator
import it.matteopinna.myroutines.sync.calendar.CopyDevice
import it.matteopinna.myroutines.sync.calendar.CopyElection
import it.matteopinna.myroutines.sync.calendar.CopyRulePreferences
import it.matteopinna.myroutines.sync.calendar.CopySettings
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

/** A device in the copy order, as the settings list shows it. */
data class CopyDeviceRow(
    val id: String,
    val name: String,
    val platform: String,
    val isThis: Boolean,
    val ready: Boolean,
    val seenAt: Long,
    val copying: Boolean,
    val late: Boolean,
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
    val blocks: Boolean = false,
    val routines: Boolean = false,
    val categories: List<CopyRuleCategory> = emptyList(),
    val projects: List<CopyRuleProject> = emptyList(),
    val categoryRules: Map<String, Boolean> = emptyMap(),
    val projectRules: Map<String, Boolean> = emptyMap(),
    val timeoutHours: Int = CopySettings.DEFAULT_TIMEOUT_HOURS,
    val cleaning: Boolean = false,
    val devices: List<CopyDeviceRow> = emptyList(),
    val copies: Long = 0,
)

/** Settings, Google Calendar, "Copia su Google" (ADR 0008, step 22e). The choices are the same on every device. */
class GoogleCopyViewModel(
    private val database: MyRoutinesDatabase,
    private val settings: KeyValueStore,
    private val outbox: SyncOutbox,
    private val coordinator: CalendarCoordinator,
    dispatchers: AppDispatchers,
    private val clock: Clock,
) : ViewModel() {
    private val copyRulesMutex = Mutex()

    private val choices =
        combine(
            combine(
                settings.observe(CopySettings.CALENDAR),
                settings.observe(CopySettings.BLOCKS),
                settings.observe(CopySettings.ROUTINES),
            ) { calendar, blocks, routines -> CopyChoices(calendar, blocks, routines) },
            combine(
                settings.observe(CopySettings.RULES),
                settings.observe(CopySettings.ORDER),
                settings.observe(CopySettings.TIMEOUT_HOURS),
                settings.observe(CopySettings.CLEANUP),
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

    private val ruleOptions =
        combine(
            database.googleCopyQueries
                .selectCopyRuleCategories()
                .asFlow()
                .mapToList(dispatchers.io),
            database.googleCopyQueries
                .selectCopyRuleProjects()
                .asFlow()
                .mapToList(dispatchers.io),
        ) { categories, projects ->
            val categoryNames = categories.associate { it.id to it.name }
            RuleOptions(
                categories.map { CopyRuleCategory(it.id, it.name) },
                projects.map { CopyRuleProject(it.id, it.name, it.category_id?.let(categoryNames::get)) },
            )
        }

    private val choicesWithRules =
        combine(choices, ruleOptions) { choice, options ->
            choice.copy(categories = options.categories, projects = options.projects)
        }

    val state: StateFlow<CopyState> =
        combine(
            choicesWithRules,
            database.googleCopyQueries
                .selectDevices()
                .asFlow()
                .mapToList(dispatchers.io),
            database.googleCopyQueries
                .countLiveCopies()
                .asFlow()
                .mapToOne(dispatchers.io),
        ) { choice, devices, copies ->
            val now = clock.now().toEpochMilliseconds()
            val timeoutMs = choice.timeoutHours * HOUR_MS
            val election = devices.map { CopyDevice(it.id, it.ready == 1L, it.seen_at, it.created_at) }
            val copier = CopyElection.copier(choice.order, election, now, timeoutMs)
            val byId = devices.associateBy { it.id }
            val ordered =
                choice.order.mapNotNull { byId[it] } +
                    devices.filter { it.id !in choice.order }.sortedBy { it.created_at }
            CopyState(
                calendarId = choice.calendar,
                blocks = choice.blocks,
                routines = choice.routines,
                categories = choice.categories,
                projects = choice.projects,
                categoryRules = choice.rules.categories,
                projectRules = choice.rules.projects,
                timeoutHours = choice.timeoutHours,
                cleaning = choice.cleanup,
                copies = copies,
                devices =
                    ordered.map {
                        CopyDeviceRow(
                            id = it.id,
                            name = it.name,
                            platform = it.platform,
                            isThis = it.id == outbox.deviceId(),
                            ready = it.ready == 1L,
                            seenAt = it.seen_at,
                            copying = it.id == copier,
                            late = now - it.seen_at > timeoutMs,
                        )
                    },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), CopyState())

    /** Empty [googleId] turns the copy off; the copies already on Google stay. */
    fun setCalendar(googleId: String) =
        change {
            settings.put(CopySettings.CALENDAR, googleId)
            if (googleId.isNotBlank()) settings.put(CopySettings.CLEANUP, "")
        }

    fun setBlocks(on: Boolean) = change { settings.put(CopySettings.BLOCKS, if (on) "1" else "") }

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

    private data class Choices(
        val calendar: String,
        val blocks: Boolean,
        val routines: Boolean,
        val rules: CopyRulePreferences,
        val order: List<String>,
        val timeoutHours: Int,
        val cleanup: Boolean,
        val categories: List<CopyRuleCategory> = emptyList(),
        val projects: List<CopyRuleProject> = emptyList(),
    )

    private data class CopyChoices(
        val calendar: String?,
        val blocks: String?,
        val routines: String?,
    )

    private data class DeviceChoices(
        val rules: String?,
        val order: String?,
        val hours: String?,
        val cleanup: String?,
    )

    private data class RuleOptions(
        val categories: List<CopyRuleCategory>,
        val projects: List<CopyRuleProject>,
    )

    private companion object {
        const val STOP_MS = 5_000L
        const val HOUR_MS = 60 * 60 * 1000L
    }
}
