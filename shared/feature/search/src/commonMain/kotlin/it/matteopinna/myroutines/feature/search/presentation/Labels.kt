package it.matteopinna.myroutines.feature.search.presentation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.ui.graphics.vector.ImageVector
import it.matteopinna.myroutines.feature.search.domain.SearchKind
import it.matteopinna.myroutines.feature.search.resources.Res
import it.matteopinna.myroutines.feature.search.resources.kind_activity
import it.matteopinna.myroutines.feature.search.resources.kind_event
import it.matteopinna.myroutines.feature.search.resources.kind_goal
import it.matteopinna.myroutines.feature.search.resources.kind_inbox
import it.matteopinna.myroutines.feature.search.resources.kind_note
import it.matteopinna.myroutines.feature.search.resources.kind_project
import it.matteopinna.myroutines.feature.search.resources.kind_routine
import it.matteopinna.myroutines.feature.search.resources.kind_task
import org.jetbrains.compose.resources.StringResource

internal fun SearchKind.label(): StringResource =
    when (this) {
        SearchKind.TASK -> Res.string.kind_task
        SearchKind.PROJECT -> Res.string.kind_project
        SearchKind.ROUTINE -> Res.string.kind_routine
        SearchKind.EVENT -> Res.string.kind_event
        SearchKind.GOAL -> Res.string.kind_goal
        SearchKind.ACTIVITY -> Res.string.kind_activity
        SearchKind.INBOX -> Res.string.kind_inbox
        SearchKind.NOTE -> Res.string.kind_note
    }

internal fun SearchKind.icon(): ImageVector =
    when (this) {
        SearchKind.TASK -> Icons.Rounded.CheckCircle
        SearchKind.PROJECT -> Icons.AutoMirrored.Rounded.List
        SearchKind.ROUTINE -> Icons.Rounded.Refresh
        SearchKind.EVENT -> Icons.Rounded.DateRange
        SearchKind.GOAL -> Icons.Rounded.Star
        SearchKind.ACTIVITY -> Icons.Rounded.PlayArrow
        SearchKind.INBOX -> Icons.Rounded.MailOutline
        SearchKind.NOTE -> Icons.Rounded.Create
    }
