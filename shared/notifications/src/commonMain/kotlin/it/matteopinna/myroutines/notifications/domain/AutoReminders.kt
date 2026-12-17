package it.matteopinna.myroutines.notifications.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** Which kind of item a group of automatic reminders is about; the settings list them in this order. */
enum class AutoKind { TASKS, EVENTS }

/** A category of tasks or a calendar that automatic reminders can be set for: [key] is stable, [title] is shown. */
data class AutoGroup(
    val key: String,
    val title: String,
    val kind: AutoKind,
)

/** An item the automatic reminders may apply to, with the [group] it belongs to. */
data class AutoCandidate(
    val group: String,
    val type: ReminderTargetType,
    val occurrence: AnchorOccurrence,
)

/**
 * Implemented by each feature for what it owns (task categories, calendars): says which groups exist and which
 * upcoming items belong to which, so a rule per group can ring without a reminder on every single item.
 */
interface AutoReminderSource {
    /** Emits whenever items or groups may have changed. */
    fun observeChanges(): Flow<Unit>

    fun observeGroups(): Flow<List<AutoGroup>>

    /** Open or upcoming items with an anchor from [from] to [to] (local days, inclusive). */
    suspend fun candidates(from: LocalDate, to: LocalDate): List<AutoCandidate>
}

/** Starts the id of the reminders made by the rules, which no row stores. */
internal const val AUTO_REMINDER_PREFIX = "auto:"

/** The rules of the automatic reminders: for each group key, how many minutes before to ring (empty: off). */
object AutoRules {
    val CHOICES = listOf(0, 5, 10, 30, 60, 24 * 60)

    fun parse(text: String?): Map<String, List<Int>> =
        text
            .orEmpty()
            .lines()
            .mapNotNull { line ->
                val (key, offsets) = line.split('\t', limit = 2).takeIf { it.size == 2 } ?: return@mapNotNull null
                val values =
                    offsets
                        .split(',')
                        .mapNotNull { it.toIntOrNull() }
                        .filter { it in 0..ReminderSpec.MAX_OFFSET_MINUTES }
                        .distinct()
                        .sorted()
                if (key.isBlank() || values.isEmpty()) null else key to values
            }.toMap()

    fun format(rules: Map<String, List<Int>>): String =
        rules.entries
            .filter { it.value.isNotEmpty() }
            .sortedBy { it.key }
            .joinToString("\n") { (key, offsets) -> key + "\t" + offsets.sorted().joinToString(",") }

    /**
     * The reminders the rules make for the items that have none of their own. An item with a reminder set by
     * hand keeps just that one.
     */
    fun remindersFor(
        rules: Map<String, List<Int>>,
        candidates: List<AutoCandidate>,
        handSet: Set<String>,
    ): List<Reminder> =
        candidates
            .filter { it.occurrence.targetId !in handSet }
            .flatMap { candidate ->
                rules[candidate.group].orEmpty().map { offset ->
                    Reminder(
                        id =
                            AUTO_REMINDER_PREFIX +
                                "${candidate.occurrence.targetId}:${candidate.occurrence.anchor.name}:$offset",
                        target = ReminderTarget(candidate.type, candidate.occurrence.targetId),
                        spec = ReminderSpec(candidate.occurrence.anchor, offset),
                    )
                }
            }.distinctBy { it.id }
}
