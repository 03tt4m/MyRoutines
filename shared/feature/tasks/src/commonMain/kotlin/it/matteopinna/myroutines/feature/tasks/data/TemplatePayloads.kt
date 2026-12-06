package it.matteopinna.myroutines.feature.tasks.data

import it.matteopinna.myroutines.feature.tasks.domain.MissedOccurrences
import it.matteopinna.myroutines.feature.tasks.domain.MonthlyBy
import it.matteopinna.myroutines.feature.tasks.domain.RecurrenceRule
import it.matteopinna.myroutines.feature.tasks.domain.RepeatAnchor
import it.matteopinna.myroutines.feature.tasks.domain.RepeatFrequency
import it.matteopinna.myroutines.feature.tasks.domain.TemplateSummary
import it.matteopinna.myroutines.notifications.domain.ReminderAnchor
import it.matteopinna.myroutines.notifications.domain.ReminderRepeat
import it.matteopinna.myroutines.notifications.domain.ReminderSpec
import kotlinx.datetime.DayOfWeek
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * What `item_template.payload` holds (format [VERSION]). Ids of categories, tags, projects and fields point to
 * the user's own items: one deleted in the meantime is skipped when the template is used. Dates are days after
 * the anchor (see `TemplateDates`).
 */
internal object TemplatePayloads {
    const val VERSION = 1L

    private val json =
        Json {
            encodeDefaults = false
            ignoreUnknownKeys = true
        }

    fun encode(task: TaskBlueprint): String = json.encodeToString(task)

    fun encode(project: ProjectBlueprint): String = json.encodeToString(project)

    fun task(payload: String): TaskBlueprint? =
        runCatching {
            json.decodeFromString<TaskBlueprint>(
                payload,
            )
        }.getOrNull()

    fun project(payload: String): ProjectBlueprint? =
        runCatching { json.decodeFromString<ProjectBlueprint>(payload) }.getOrNull()
}

@Serializable
internal data class TaskBlueprint(
    val title: String,
    val notes: String = "",
    val priority: Int = 0,
    val asap: Boolean = false,
    val tier: String? = null,
    val estimateMinutes: Int? = null,
    val context: String? = null,
    val energy: String? = null,
    val categoryId: String? = null,
    val projectId: String? = null,
    val tagIds: List<String> = emptyList(),
    val dueOffset: Int? = null,
    val hardDeadline: Boolean = false,
    val plannedOffset: Int? = null,
    val checklist: List<String> = emptyList(),
    val subtasks: List<String> = emptyList(),
    val rule: RuleBlueprint? = null,
    val reminders: List<ReminderBlueprint> = emptyList(),
    /** Field id to stored value. */
    val fields: Map<String, String> = emptyMap(),
    /** Index in [ProjectBlueprint.milestones]; only in project templates. */
    val milestone: Int? = null,
    /** The user's places (spec §3); dropped when the template is used if the place is gone. */
    val placeId: String? = null,
    val nextPlaceId: String? = null,
    /** Schedule and effort (ADR 0019): dates as days after the anchor, like [dueOffset]. */
    val startOffset: Int? = null,
    val preferredOffset: Int? = null,
    val estimateMinMinutes: Int? = null,
    val estimateMaxMinutes: Int? = null,
    val opportunistic: Boolean = false,
    val difficulty: Int? = null,
    /** The "not before" day (ADR 0022), as days after the anchor. */
    val earliestOffset: Int? = null,
)

@Serializable
internal data class RuleBlueprint(
    val frequency: String,
    val interval: Int = 1,
    val days: List<String> = emptyList(),
    val anchor: String = RepeatAnchor.SCHEDULE.name,
    val maxCount: Int? = null,
    val horizonDays: Int = 0,
    val missed: String = MissedOccurrences.KEEP.name,
    val keepDays: Int? = null,
    val monthlyBy: String = MonthlyBy.DAY.name,
) {
    /** The end date is not kept: a template used later would end before it starts. */
    fun toRule(): RecurrenceRule =
        RecurrenceRule(
            frequency = RepeatFrequency.fromStorage(frequency),
            interval = interval,
            days = days.mapNotNull { day -> DayOfWeek.entries.firstOrNull { it.name == day } }.toSet(),
            anchor = RepeatAnchor.fromStorage(anchor),
            maxCount = maxCount,
            horizonDays = horizonDays,
            missed = MissedOccurrences.fromStorage(missed),
            keepDays = keepDays,
            monthlyBy = MonthlyBy.entries.firstOrNull { it.name == monthlyBy } ?: MonthlyBy.DAY,
        )

    companion object {
        fun of(rule: RecurrenceRule) =
            RuleBlueprint(
                frequency = rule.frequency.name,
                interval = rule.interval,
                days = rule.days.map { it.name }.sorted(),
                anchor = rule.anchor.name,
                maxCount = rule.maxCount,
                horizonDays = rule.horizonDays,
                missed = rule.missed.name,
                keepDays = rule.keepDays,
                monthlyBy = rule.monthlyBy.name,
            )
    }
}

@Serializable
internal data class ReminderBlueprint(
    val anchor: String,
    val offsetMinutes: Int,
    val atMinute: Int? = null,
    val important: Boolean = false,
    val repeatMinutes: Int? = null,
    val repeatTimes: Int = 0,
    val escalate: Boolean = false,
) {
    fun toSpec(): ReminderSpec? =
        ReminderAnchor.entries.firstOrNull { it.name == anchor }?.let {
            ReminderSpec(
                it,
                offsetMinutes,
                atMinute,
                important,
                ReminderRepeat.fromStorage(repeatMinutes?.toLong(), repeatTimes.toLong(), if (escalate) 1 else 0),
            )
        }

    companion object {
        fun of(
            spec: ReminderSpec,
        ) = ReminderBlueprint(
            spec.anchor.name,
            spec.offsetMinutes,
            spec.atMinute,
            spec.important,
            spec.repeat?.everyMinutes,
            spec.repeat?.times ?: 0,
            spec.repeat?.escalate == true,
        )
    }
}

@Serializable
internal data class MilestoneBlueprint(
    val title: String,
    val notes: String = "",
    val dueOffset: Int? = null,
)

@Serializable
internal data class LinkBlueprint(
    val kind: String,
    val title: String,
    val url: String? = null,
    val targetId: String? = null,
)

@Serializable
internal data class ProjectBlueprint(
    val objective: String = "",
    val notes: String = "",
    val priority: Int = 0,
    val categoryId: String? = null,
    val color: Int = 0,
    val tagIds: List<String> = emptyList(),
    val fields: Map<String, String> = emptyMap(),
    /** Days from start to deadline. */
    val dueOffset: Int? = null,
    val milestones: List<MilestoneBlueprint> = emptyList(),
    val links: List<LinkBlueprint> = emptyList(),
    val tasks: List<TaskBlueprint> = emptyList(),
)

internal fun TaskBlueprint.summary() =
    TemplateSummary(
        subtasks = subtasks.size,
        checklist = checklist.size,
        fields = fields.size,
        reminders = reminders.size,
        repeats = rule != null,
    )

internal fun ProjectBlueprint.summary() =
    TemplateSummary(
        tasks = tasks.size,
        subtasks = tasks.sumOf { it.subtasks.size },
        checklist = tasks.sumOf { it.checklist.size },
        milestones = milestones.size,
        links = links.size,
        fields = fields.size,
        reminders = tasks.sumOf { it.reminders.size },
        repeats = tasks.any { it.rule != null },
    )
