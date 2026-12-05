package it.matteopinna.myroutines.feature.projects.domain

import it.matteopinna.myroutines.core.error.AppError
import it.matteopinna.myroutines.core.project.ProjectCalendarEvent
import it.matteopinna.myroutines.core.time.MS_PER_MINUTE
import it.matteopinna.myroutines.feature.tasks.domain.Project
import it.matteopinna.myroutines.feature.tasks.domain.ProjectLinkKind
import it.matteopinna.myroutines.feature.tasks.domain.ProjectMilestone
import it.matteopinna.myroutines.feature.tasks.domain.Task
import it.matteopinna.myroutines.feature.tasks.domain.TaskState
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** A document or link of a project (spec §3 Notes/files): files stay where they are, only the link is kept. */
data class ProjectLink(
    val id: String,
    val kind: ProjectLinkKind,
    val title: String,
    val url: String? = null,
    val targetId: String? = null,
    /** Current title of the routine; null when it was deleted. */
    val targetTitle: String? = null,
) {
    val isDrive: Boolean get() = url?.let(::isDriveUrl) == true
}

/** A Google Drive, Docs, Sheets or Slides address. */
fun isDriveUrl(url: String): Boolean {
    val host = hostOf(url).lowercase()
    return host == "drive.google.com" || host == "docs.google.com"
}

private fun hostOf(url: String): String = url.substringAfter("://", url).substringBefore('/').substringBefore('?')

/**
 * The address the user typed, ready to open: trimmed, with `https://` when no scheme is given.
 * Null when it cannot be an address (empty, with spaces, without a dot in the host, or another scheme).
 */
fun normalizeUrl(input: String): String? {
    val text = input.trim()
    if (text.isEmpty() || text.any { it.isWhitespace() }) return null
    val scheme = text.substringBefore("://", "").lowercase()
    val withScheme =
        when {
            !text.contains("://") -> "https://$text"
            scheme == "http" || scheme == "https" -> text
            else -> return null
        }
    val host = hostOf(withScheme)
    return withScheme.takeIf { host.contains('.') && !host.startsWith('.') && !host.endsWith('.') }
}

/** A title for a link added without one: the host, without `www.`. */
fun titleFromUrl(url: String): String = hostOf(url).removePrefix("www.")

/** A goal that counts the project; it is linked from the goal's page. */
data class LinkedGoal(
    val id: String,
    val title: String,
    val state: String,
)

/** A routine that can be linked to a project. */
data class RoutineChoice(
    val id: String,
    val title: String,
)

/** A Ledger entry on one of the project's tasks (spec §3 Projects "activity"). */
data class ProjectEntry(
    val id: String,
    val title: String,
    val taskTitle: String,
    val startedAt: Instant,
    val minutes: Int,
)

/** One week of a project's analysis: Ledger time and tasks completed, Monday to Sunday. */
data class ProjectWeek(
    val start: LocalDate,
    val minutes: Int,
    val completed: Int,
)

/** Monday of the week [day] is in. */
fun weekStart(day: LocalDate): LocalDate = day.minus(day.dayOfWeek.ordinal, DateTimeUnit.DAY)

/** The first day the analysis counts, for loading only the entries it needs. */
fun analysisStart(today: LocalDate, weeks: Int = ANALYSIS_WEEKS): LocalDate =
    weekStart(today).minus(weeks - 1, DateTimeUnit.WEEK)

/**
 * The last [weeks] weeks up to the one of [today], oldest first: minutes from the Ledger entries
 * ([entries]: start and milliseconds) and tasks completed, both counted on the local day they happened.
 */
fun projectWeeks(
    entries: List<Pair<Instant, Long>>,
    tasks: List<Task>,
    today: LocalDate,
    zone: TimeZone,
    weeks: Int = ANALYSIS_WEEKS,
): List<ProjectWeek> {
    val first = analysisStart(today, weeks)

    fun index(day: LocalDate): Int? =
        if (day <
            first
        ) {
            null
        } else {
            (first.daysUntil(day) / DAYS_PER_WEEK).takeIf { it < weeks }
        }
    val minutes = LongArray(weeks)
    entries.forEach { (start, ms) -> index(start.toLocalDateTime(zone).date)?.let { minutes[it] += ms } }
    val completed = IntArray(weeks)
    tasks.forEach { task ->
        val at = task.completedAt?.takeIf { task.state == TaskState.COMPLETED } ?: return@forEach
        index(at.toLocalDateTime(zone).date)?.let { completed[it]++ }
    }
    return (0 until weeks).map { i ->
        ProjectWeek(first.plus(i, DateTimeUnit.WEEK), (minutes[i] / MS_PER_MINUTE).toInt(), completed[i])
    }
}

const val ANALYSIS_WEEKS = 8
private const val DAYS_PER_WEEK = 7

/** What a day of the project calendar holds: tasks planned or due that day, milestones due that day. */
data class ProjectDay(
    val date: LocalDate,
    val planned: List<Task>,
    val due: List<Task>,
    val milestones: List<ProjectMilestone>,
    val calendarEvents: List<ProjectCalendarEvent> = emptyList(),
) {
    val isEmpty: Boolean get() = planned.isEmpty() && due.isEmpty() && milestones.isEmpty() && calendarEvents.isEmpty()
    val count: Int get() = planned.size + due.size + milestones.size + calendarEvents.size
}

/**
 * The weeks (Monday to Sunday) that cover the month of [anyDay], each day with what the project has on it.
 * Days outside the month fill the first and last week. A task planned and due the same day shows once, as due.
 */
fun projectMonth(
    tasks: List<Task>,
    milestones: List<ProjectMilestone>,
    anyDay: LocalDate,
    calendarEvents: List<ProjectCalendarEvent> = emptyList(),
): List<List<ProjectDay>> {
    val firstOfMonth = LocalDate(anyDay.year, anyDay.month, 1)
    val lastOfMonth = firstOfMonth.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)
    val start = weekStart(firstOfMonth)
    val end = weekStart(lastOfMonth).plus(DAYS_PER_WEEK - 1, DateTimeUnit.DAY)
    val shown = tasks.filter { it.state != TaskState.CANCELLED && it.state != TaskState.ARCHIVED }
    val planned =
        shown
            .filter { it.plannedDate != null && it.plannedDate != it.dueDate }
            .mapNotNull { it.plannedDate?.let { date -> date to it } }
            .groupBy({ it.first }, { it.second })
    val due =
        shown
            .filter { it.dueDate != null }
            .mapNotNull { it.dueDate?.let { date -> date to it } }
            .groupBy({ it.first }, { it.second })
    val steps =
        milestones
            .filter { it.dueDate != null }
            .mapNotNull { it.dueDate?.let { date -> date to it } }
            .groupBy({ it.first }, { it.second })
    val events = calendarEvents.groupBy { it.start.date }
    return generateSequence(start) { it.plus(1, DateTimeUnit.DAY) }
        .takeWhile { it <= end }
        .map { day ->
            ProjectDay(day, planned[day].orEmpty(), due[day].orEmpty(), steps[day].orEmpty(), events[day].orEmpty())
        }.toList()
        .chunked(DAYS_PER_WEEK)
}

/** How the project's own task list is split. */
enum class ProjectTaskGrouping {
    MILESTONE,
    STATE,
    NONE,
}

/** A section of the project's task list; both keys null is "no milestone" or the single ungrouped section. */
data class ProjectTaskSection(
    val milestone: ProjectMilestone? = null,
    val state: TaskState? = null,
    val tasks: List<Task>,
)

/**
 * The project's open tasks split by [grouping]: by milestone in the milestones' order (tasks without one
 * last), by state in workflow order, or all together. Closed tasks are not here: the screen lists them apart.
 */
fun projectTaskSections(
    tasks: List<Task>,
    milestones: List<ProjectMilestone>,
    grouping: ProjectTaskGrouping,
): List<ProjectTaskSection> {
    val open = tasks.filter { it.state.isOpen }
    return when (grouping) {
        ProjectTaskGrouping.NONE -> {
            listOfNotNull(open.takeIf { it.isNotEmpty() }?.let { ProjectTaskSection(tasks = it) })
        }

        ProjectTaskGrouping.STATE -> {
            TaskState.entries.mapNotNull { state ->
                open
                    .filter { it.state == state }
                    .takeIf { it.isNotEmpty() }
                    ?.let { ProjectTaskSection(state = state, tasks = it) }
            }
        }

        ProjectTaskGrouping.MILESTONE -> {
            val known = milestones.mapTo(mutableSetOf()) { it.id }
            val byMilestone = open.groupBy { task -> task.milestoneId?.takeIf { it in known } }
            milestones.mapNotNull { milestone ->
                byMilestone[milestone.id]?.let { ProjectTaskSection(milestone = milestone, tasks = it) }
            } + listOfNotNull(byMilestone[null]?.let { ProjectTaskSection(tasks = it) })
        }
    }
}
