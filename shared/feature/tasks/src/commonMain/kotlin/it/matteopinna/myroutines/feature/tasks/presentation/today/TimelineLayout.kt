package it.matteopinna.myroutines.feature.tasks.presentation.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.SlotSummary
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import kotlinx.coroutines.delay

@Composable
internal fun TimelineLayout(title: String, parts: TimelineParts, modifier: Modifier) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        if (LayoutWidths.isWide(maxWidth)) {
            WideTimeline(title, parts)
        } else {
            NarrowTimeline(title, parts)
        }
    }
}

@Composable
private fun WideTimeline(title: String, parts: TimelineParts) {
    val spacing = AppTheme.spacing
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(spacing.sectionGap)) {
        LazyColumn(
            modifier = Modifier.weight(1f).widthIn(max = LayoutWidths.contentMax).fillMaxHeight(),
            contentPadding = PaddingValues(start = spacing.pageHorizontal, bottom = BOTTOM_SPACE),
            verticalArrangement = Arrangement.spacedBy(spacing.denseRowGap),
        ) {
            item(key = "header") { PageHeader(title = title) }
            item(key = "now-bar") { parts.now() }
            parts.main(this)
        }
        LazyColumn(
            modifier = Modifier.widthIn(max = LayoutWidths.sideMax).weight(SIDE_WEIGHT).fillMaxHeight(),
            contentPadding =
                PaddingValues(end = spacing.pageHorizontal, top = HEADER_OFFSET, bottom = BOTTOM_SPACE),
            verticalArrangement = Arrangement.spacedBy(spacing.denseRowGap),
        ) {
            parts.overview?.let { item(key = "overview") { SlotOverview(it, parts.closeOverview) } }
            parts.side(this)
        }
    }
}

/** On a phone the overview is a sheet from the bottom. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NarrowTimeline(title: String, parts: TimelineParts) {
    val spacing = AppTheme.spacing
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding =
            PaddingValues(start = spacing.pageHorizontal, end = spacing.pageHorizontal, bottom = BOTTOM_SPACE),
        verticalArrangement = Arrangement.spacedBy(spacing.denseRowGap),
    ) {
        item(key = "header") { PageHeader(title = title) }
        item(key = "now-bar") { parts.now() }
        parts.side(this)
        parts.main(this)
    }
    // The sheet waits a moment, so that the second tap of a double tap still reaches the entry.
    var shown by remember { mutableStateOf<String?>(null) }
    val selected = parts.overview?.title
    LaunchedEffect(selected) {
        if (selected != null) delay(DOUBLE_TAP_MS)
        shown = selected
    }
    val overview = parts.overview
    if (overview != null && shown == selected) {
        ModalBottomSheet(onDismissRequest = parts.closeOverview) {
            SlotOverviewContent(overview, parts.closeOverview, Modifier.padding(horizontal = spacing.pageHorizontal))
        }
    }
}

private const val DOUBLE_TAP_MS = 350L
private const val SIDE_WEIGHT = 0.8f
private val HEADER_OFFSET = 72.dp
private val BOTTOM_SPACE = 96.dp
