package it.matteopinna.myroutines.feature.tasks.domain

import it.matteopinna.myroutines.core.inbox.ConversionType
import it.matteopinna.myroutines.core.work.WorkContext
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus

private const val LAST_HOUR = 23
private const val LAST_MINUTE = 59

/** What an Inbox capture could become; [type] null means a task. */
data class InboxHint(
    val type: ConversionType?,
    val date: LocalDate?,
    val time: LocalTime?,
    val projectId: String?,
    /** Keep the capture as a note of this kind instead of doing something with it (ADR 0024). */
    val note: NoteKind? = null,
    val priority: Priority? = null,
    val estimateMinutes: Int? = null,
    val categoryId: String? = null,
    val tagIds: Set<String> = emptySet(),
    val context: WorkContext? = null,
)

private const val MAX_AHEAD = 365
private const val DAYS_PER_WEEK = 7

/** Local rules that read a day, a time and a project in a capture, without any AI (spec §2 Classification). */
object InboxHints {
    /** Null when [text] has neither a day nor the name of an open project: a time alone proposes nothing. */
    fun suggest(
        text: String,
        projects: List<Project>,
        today: LocalDate,
        categories: List<Label> = emptyList(),
        tags: List<Label> = emptyList(),
    ): InboxHint? {
        noteKind(text)?.let { return InboxHint(null, null, null, null, note = it) }
        val date = date(text, today)
        val projectId = project(text, projects)
        val extras = InboxFacts.read(text, categories, tags)
        if (date == null && projectId == null && !extras.any) return null
        val time = time(text)
        val type = ConversionType.EVENT.takeIf { date != null && time != null }
        return InboxHint(
            type,
            date,
            time,
            projectId,
            priority = extras.priority,
            estimateMinutes = extras.minutes,
            categoryId = extras.categoryId,
            tagIds = extras.tagIds,
            context = extras.context,
        )
    }

    /** Link, idea, note or reference: a web address, or a word that says so at the start. */
    private fun noteKind(text: String): NoteKind? =
        when {
            NoteContent.addressIn(text) != null -> {
                NoteKind.LINK
            }

            else -> {
                leads.firstNotNullOfOrNull { (pattern, kind) ->
                    kind.takeIf { pattern.containsMatchIn(text.trim()) }
                }
            }
        }

    private val leads =
        listOf(
            Regex("""^idea\b\s*[:\-]""", RegexOption.IGNORE_CASE) to NoteKind.IDEA,
            Regex("""^(nota|appunto)\b\s*[:\-]""", RegexOption.IGNORE_CASE) to NoteKind.NOTE,
            Regex("""^(rif|riferimento)\b(\.|\s*[:\-])""", RegexOption.IGNORE_CASE) to NoteKind.REFERENCE,
        )

    private val relativeDays = mapOf("oggi" to 0, "domani" to 1, "dopodomani" to 2)

    private val weekdays =
        mapOf(
            "luned[ìi]" to DayOfWeek.MONDAY,
            "marted[ìi]" to DayOfWeek.TUESDAY,
            "mercoled[ìi]" to DayOfWeek.WEDNESDAY,
            "gioved[ìi]" to DayOfWeek.THURSDAY,
            "venerd[ìi]" to DayOfWeek.FRIDAY,
            "sabato" to DayOfWeek.SATURDAY,
            "domenica" to DayOfWeek.SUNDAY,
        )

    private class DateRule(
        val pattern: Regex,
        val read: (MatchResult, LocalDate) -> LocalDate?,
    )

    private val dateRules: List<DateRule> =
        relativeDays.map { (word, days) -> DateRule(words(word)) { _, today -> today.plus(days, DateTimeUnit.DAY) } } +
            weekdays.map { (word, day) -> DateRule(words(word)) { _, today -> today.next(day) } } +
            DateRule(words("""tra\s+(\d{1,4})\s+(giorn[oi]|settiman[ae])""")) { match, today ->
                val amount = match.groupValues[1].toInt()
                val unit = if (match.groupValues[2].startsWith("g", ignoreCase = true)) 1 else DAYS_PER_WEEK
                if (amount in 1..MAX_AHEAD) today.plus(amount * unit, DateTimeUnit.DAY) else null
            } +
            DateRule(Regex("""(?<![\p{L}\p{N}/])(\d{1,2})/(\d{1,2})(?:/(\d{4}))?(?![\p{L}\p{N}/])""")) { match, today ->
                val (day, month, year) = match.destructured
                if (year.isNotEmpty()) {
                    dateOrNull(year.toInt(), month.toInt(), day.toInt())
                } else {
                    // Without a year the next such day is meant; 29/02 waits for a leap year at most one ahead.
                    dateOrNull(today.year, month.toInt(), day.toInt())?.takeIf { it >= today }
                        ?: dateOrNull(today.year + 1, month.toInt(), day.toInt())
                }
            }

    /** "alle 15", "alle 15:30", "alle 9.45". */
    private val timePattern =
        Regex(
            """(?<![\p{L}\p{N}])alle\s+(\d{1,2})(?:[:.](\d{2}))?(?![\p{L}\p{N}/]|[:.]\p{N})""",
            RegexOption.IGNORE_CASE,
        )

    private fun words(pattern: String) =
        Regex(
            """(?<![\p{L}\p{N}])(?:$pattern)(?![\p{L}\p{N}])""",
            RegexOption.IGNORE_CASE,
        )

    /** The first readable day in the order of the text. */
    private fun date(text: String, today: LocalDate): LocalDate? =
        dateRules
            .flatMap { rule -> rule.pattern.findAll(text).map { it to rule } }
            .sortedBy { (match, _) -> match.range.first }
            .firstNotNullOfOrNull { (match, rule) -> rule.read(match, today) }

    private fun time(text: String): LocalTime? =
        timePattern.findAll(text).firstNotNullOfOrNull { match ->
            val hour = match.groupValues[1].toInt()
            val minute = match.groupValues[2].ifEmpty { "0" }.toInt()
            if (hour in 0..LAST_HOUR && minute in 0..LAST_MINUTE) LocalTime(hour, minute) else null
        }

    /** The open project named in [text]; with more than one, the longest name is the most specific. */
    private fun project(text: String, projects: List<Project>): String? =
        projects
            .filter { it.state.isOpen && it.name.isNotBlank() }
            .filter { words(Regex.escape(it.name.trim())).containsMatchIn(text) }
            .maxByOrNull { it.name.trim().length }
            ?.id

    private fun LocalDate.next(day: DayOfWeek): LocalDate {
        val ahead = (day.isoDayNumber - dayOfWeek.isoDayNumber + DAYS_PER_WEEK) % DAYS_PER_WEEK
        return plus(if (ahead == 0) DAYS_PER_WEEK else ahead, DateTimeUnit.DAY)
    }

    private fun dateOrNull(year: Int, month: Int, day: Int): LocalDate? =
        runCatching { LocalDate(year, month, day) }.getOrNull()
}
