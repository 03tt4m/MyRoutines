package it.matteopinna.myroutines.feature.tasks.presentation.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.LayoutWidths
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme

@Composable
internal fun TodayLayout(
    title: String,
    sections: List<TodaySection>,
    sectionItems: LazyListScope.(TodaySection) -> Unit,
    modifier: Modifier,
) {
    val spacing = AppTheme.spacing
    BoxWithConstraints(modifier.fillMaxSize()) {
        if (LayoutWidths.isWide(maxWidth)) {
            // Wide window (style guide): the tasks of the day on the left, calendar, routines and goals beside them.
            val main = sections.filter { it in MAIN_SECTIONS }
            val side = sections.filterNot { it in MAIN_SECTIONS }
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(spacing.sectionGap)) {
                LazyColumn(
                    modifier = Modifier.weight(1f).widthIn(max = LayoutWidths.contentMax).fillMaxHeight(),
                    contentPadding = PaddingValues(start = spacing.pageHorizontal, bottom = BOTTOM_SPACE),
                    verticalArrangement = Arrangement.spacedBy(spacing.denseRowGap),
                ) {
                    item(key = "header") { PageHeader(title = title) }
                    main.forEach { sectionItems(it) }
                }
                if (side.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier.widthIn(max = LayoutWidths.sideMax).weight(0.8f).fillMaxHeight(),
                        contentPadding =
                            PaddingValues(
                                end = spacing.pageHorizontal,
                                top = HEADER_OFFSET,
                                bottom = BOTTOM_SPACE,
                            ),
                        verticalArrangement = Arrangement.spacedBy(spacing.denseRowGap),
                    ) {
                        side.forEach { sectionItems(it) }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding =
                    PaddingValues(start = spacing.pageHorizontal, end = spacing.pageHorizontal, bottom = BOTTOM_SPACE),
                verticalArrangement = Arrangement.spacedBy(spacing.denseRowGap),
            ) {
                item(key = "header") { PageHeader(title = title) }
                sections.forEach { sectionItems(it) }
            }
        }
    }
}

/** Sections that stay in the main column on a wide window; the others go to the side column. */
private val MAIN_SECTIONS = setOf(TodaySection.INBOX, TodaySection.AGENDA)

/** Lines the side column up with the first card under the page title. */
private val HEADER_OFFSET = 72.dp

/** Room under the last row for the floating buttons. */
private val BOTTOM_SPACE = 96.dp
