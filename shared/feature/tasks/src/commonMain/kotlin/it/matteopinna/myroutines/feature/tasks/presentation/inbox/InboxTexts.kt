package it.matteopinna.myroutines.feature.tasks.presentation.inbox

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import it.matteopinna.myroutines.core.inbox.ConversionType
import it.matteopinna.myroutines.feature.tasks.domain.NoteKind
import it.matteopinna.myroutines.feature.tasks.domain.Priority
import it.matteopinna.myroutines.feature.tasks.resources.Res
import it.matteopinna.myroutines.feature.tasks.resources.inbox_hint_after_tomorrow
import it.matteopinna.myroutines.feature.tasks.resources.inbox_hint_at
import it.matteopinna.myroutines.feature.tasks.resources.inbox_hint_event
import it.matteopinna.myroutines.feature.tasks.resources.inbox_hint_for
import it.matteopinna.myroutines.feature.tasks.resources.inbox_hint_high
import it.matteopinna.myroutines.feature.tasks.resources.inbox_hint_keep
import it.matteopinna.myroutines.feature.tasks.resources.inbox_hint_low
import it.matteopinna.myroutines.feature.tasks.resources.inbox_hint_minutes
import it.matteopinna.myroutines.feature.tasks.resources.inbox_hint_on_date
import it.matteopinna.myroutines.feature.tasks.resources.inbox_hint_place
import it.matteopinna.myroutines.feature.tasks.resources.inbox_hint_project
import it.matteopinna.myroutines.feature.tasks.resources.inbox_hint_task
import it.matteopinna.myroutines.feature.tasks.resources.inbox_hint_today
import it.matteopinna.myroutines.feature.tasks.resources.inbox_hint_tomorrow
import it.matteopinna.myroutines.feature.tasks.resources.inbox_type_event
import it.matteopinna.myroutines.feature.tasks.resources.inbox_type_goal
import it.matteopinna.myroutines.feature.tasks.resources.inbox_type_idea
import it.matteopinna.myroutines.feature.tasks.resources.inbox_type_link
import it.matteopinna.myroutines.feature.tasks.resources.inbox_type_note
import it.matteopinna.myroutines.feature.tasks.resources.inbox_type_project
import it.matteopinna.myroutines.feature.tasks.resources.inbox_type_reference
import it.matteopinna.myroutines.feature.tasks.resources.inbox_type_routine
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.number
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal fun ConversionType.label(): StringResource =
    when (this) {
        ConversionType.PROJECT -> Res.string.inbox_type_project
        ConversionType.EVENT -> Res.string.inbox_type_event
        ConversionType.ROUTINE -> Res.string.inbox_type_routine
        ConversionType.GOAL -> Res.string.inbox_type_goal
    }

internal fun ConversionType.icon(): ImageVector =
    when (this) {
        ConversionType.PROJECT -> Icons.Rounded.Menu
        ConversionType.EVENT -> Icons.Rounded.DateRange
        ConversionType.ROUTINE -> Icons.Rounded.Refresh
        ConversionType.GOAL -> Icons.Rounded.Star
    }

internal fun NoteKind.label(): StringResource =
    when (this) {
        NoteKind.IDEA -> Res.string.inbox_type_idea
        NoteKind.NOTE -> Res.string.inbox_type_note
        NoteKind.LINK -> Res.string.inbox_type_link
        NoteKind.REFERENCE -> Res.string.inbox_type_reference
    }

internal fun NoteKind.icon(): ImageVector =
    when (this) {
        NoteKind.IDEA -> Icons.Rounded.Star
        NoteKind.NOTE -> Icons.Rounded.Create
        NoteKind.LINK -> Icons.Rounded.Share
        NoteKind.REFERENCE -> Icons.Rounded.Info
    }

/** "Proposta: Evento domani alle 15:00" or "Proposta: Attività per il 15/12 nel progetto Tesi". */
@Composable
internal fun InboxSuggestion.label(): String {
    hint.note?.let { return stringResource(Res.string.inbox_hint_keep, stringResource(it.label())) }
    val isEvent = hint.type == ConversionType.EVENT
    val parts = mutableListOf(stringResource(if (isEvent) Res.string.inbox_hint_event else Res.string.inbox_hint_task))
    hint.date?.let {
        val day = dayText(it, today)
        parts += if (isEvent) day else stringResource(Res.string.inbox_hint_for, day)
    }
    // A task has no time of day: only an event proposal shows it.
    hint.time?.takeIf { isEvent }?.let { parts += stringResource(Res.string.inbox_hint_at, it.toString()) }
    projectName?.let { parts += stringResource(Res.string.inbox_hint_project, it) }
    parts += extraParts()
    return parts.joinToString(" ")
}

@Composable
private fun dayText(date: LocalDate, today: LocalDate): String =
    when (today.daysUntil(date)) {
        0 -> {
            stringResource(Res.string.inbox_hint_today)
        }

        1 -> {
            stringResource(Res.string.inbox_hint_tomorrow)
        }

        2 -> {
            stringResource(Res.string.inbox_hint_after_tomorrow)
        }

        else -> {
            val short = "${date.day}/${date.month.number}"
            stringResource(Res.string.inbox_hint_on_date, if (date.year == today.year) short else "$short/${date.year}")
        }
    }

/** Priority, minutes, place, category and tags of a proposal, as short words. */
@Composable
private fun InboxSuggestion.extraParts(): List<String> =
    listOfNotNull(
        hint.priority?.let {
            stringResource(
                if (it ==
                    Priority.HIGH
                ) {
                    Res.string.inbox_hint_high
                } else {
                    Res.string.inbox_hint_low
                },
            )
        },
        hint.estimateMinutes?.let { stringResource(Res.string.inbox_hint_minutes, it) },
        hint.context?.let { stringResource(Res.string.inbox_hint_place, it.name.lowercase()) },
    ) + names
