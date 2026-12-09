package it.matteopinna.myroutines.feature.tasks.presentation.today

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.designsystem.component.SlotSummary

/** What the schedule page is made of; [overview] is the selected entry, if any. */
internal class TimelineParts(
    val now: @Composable () -> Unit,
    val main: LazyListScope.() -> Unit,
    val side: LazyListScope.() -> Unit,
    val overview: SlotSummary?,
    val closeOverview: () -> Unit,
)
