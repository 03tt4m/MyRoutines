package it.matteopinna.myroutines.feature.calendar.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.FilterChip
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.component.SegmentedPills
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.CalendarItem
import it.matteopinna.myroutines.feature.calendar.domain.CalendarLayer
import it.matteopinna.myroutines.feature.calendar.presentation.planner.TripNoticeBar
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.commitments_title
import it.matteopinna.myroutines.feature.calendar.resources.filters
import it.matteopinna.myroutines.feature.calendar.resources.filters_hide
import it.matteopinna.myroutines.feature.calendar.resources.go_next
import it.matteopinna.myroutines.feature.calendar.resources.go_previous
import it.matteopinna.myroutines.feature.calendar.resources.go_today
import it.matteopinna.myroutines.feature.calendar.resources.new_event
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun CalendarPane(
    title: String,
    state: CalendarUiState?,
    viewModel: CalendarViewModel,
    onItemClick: (CalendarItem) -> Unit,
    onNew: (LocalDateTime?) -> Unit,
    modifier: Modifier,
    onNewRange: ((LocalDateTime, LocalDateTime) -> Unit)? = null,
    preview: GridPreview? = null,
) {
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var listing by rememberSaveable { mutableStateOf(false) }
    if (listing) {
        val commitments by viewModel.commitments.collectAsStateWithLifecycle()
        CommitmentsDialog(commitments, onOpen = {
            listing = false
            onItemClick(it)
        }, onClose = { listing = false })
    }
    Column(modifier.padding(horizontal = AppTheme.spacing.pageHorizontal)) {
        PageHeader(title = title) {
            TextButton(onClick = { listing = true }) { Text(stringResource(Res.string.commitments_title)) }
            Button(onClick = { onNew(null) }) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Text(stringResource(Res.string.new_event), Modifier.padding(start = 8.dp))
            }
        }
        if (state != null) {
            Toolbar(state, viewModel, showFilters, onToggleFilters = { showFilters = !showFilters })
            if (showFilters) LayerFilters(state.hidden, viewModel::toggleLayer)
            val content = Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp)
            when (state.view) {
                CalendarView.DAY, CalendarView.THREE_DAYS, CalendarView.WEEK -> {
                    val notices by viewModel.tripNotices.collectAsStateWithLifecycle()
                    TripNoticeBar(
                        notices,
                        state.today,
                        onMove = { item, minutes -> viewModel.moveItem(item, 0, minutes) },
                        onApprove = viewModel::approveOverlap,
                    )
                    TimeGrid(
                        days = state.days,
                        items = state.items,
                        today = state.today,
                        now = state.now,
                        onItemClick = onItemClick,
                        onSlotClick = onNew,
                        onDayClick = viewModel::openDay,
                        modifier = content,
                        onItemMove = viewModel::moveItem,
                        onItemResize = viewModel::resizeItem,
                        onRangeCreate = onNewRange,
                        preview = preview,
                    )
                }

                CalendarView.MONTH -> {
                    MonthGrid(
                        days = state.days,
                        anchor = state.anchor,
                        items = state.items,
                        today = state.today,
                        onDayClick = viewModel::openDay,
                        onItemClick = onItemClick,
                        modifier = content,
                    )
                }

                CalendarView.AGENDA -> {
                    AgendaList(
                        days = state.days,
                        items = state.items,
                        today = state.today,
                        onItemClick = onItemClick,
                        modifier = content,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Toolbar(
    state: CalendarUiState,
    viewModel: CalendarViewModel,
    showFilters: Boolean,
    onToggleFilters: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = viewModel::goToday) { Text(stringResource(Res.string.go_today)) }
        IconButton(onClick = { viewModel.shift(-1) }) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = stringResource(Res.string.go_previous),
            )
        }
        IconButton(onClick = { viewModel.shift(1) }) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = stringResource(Res.string.go_next))
        }
        Text(
            periodLabel(state.view, state.from, state.to, state.anchor),
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 8.dp),
        )
    }
    // Wraps on a phone: in a plain row the views took the whole width and the filters had none.
    FlowRow(Modifier.fillMaxWidth()) {
        val views = CalendarView.entries
        SegmentedPills(
            options = views.map { stringResource(it.label()) },
            selected = views.indexOf(state.view),
            onSelected = { viewModel.selectView(views[it]) },
            modifier = Modifier.align(Alignment.CenterVertically),
        )
        TextButton(onClick = onToggleFilters, modifier = Modifier.align(Alignment.CenterVertically)) {
            Text(stringResource(if (showFilters) Res.string.filters_hide else Res.string.filters))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LayerFilters(hidden: Set<CalendarLayer>, onToggle: (CalendarLayer) -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        CalendarLayer.entries.forEach { layer ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = layer !in hidden,
                onClick = { onToggle(layer) },
                label = { Text(stringResource(layer.label())) },
            )
        }
    }
}
