package it.matteopinna.myroutines.feature.calendar.presentation.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.TextButton
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import it.matteopinna.myroutines.feature.calendar.domain.planner.DayProfile
import it.matteopinna.myroutines.feature.calendar.domain.review.PlanReview
import it.matteopinna.myroutines.feature.calendar.presentation.planner.label
import it.matteopinna.myroutines.feature.calendar.resources.Res
import it.matteopinna.myroutines.feature.calendar.resources.planner_profile
import it.matteopinna.myroutines.feature.calendar.resources.review_close
import it.matteopinna.myroutines.feature.calendar.resources.review_note
import it.matteopinna.myroutines.feature.calendar.resources.review_open_planner
import it.matteopinna.myroutines.feature.calendar.resources.review_rating
import it.matteopinna.myroutines.feature.calendar.resources.review_section_feeling
import it.matteopinna.myroutines.feature.calendar.resources.review_section_tomorrow
import it.matteopinna.myroutines.feature.calendar.resources.review_skip
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Tomorrow(profile: DayProfile, onProfile: (DayProfile) -> Unit, onOpenPlanner: () -> Unit) {
    SectionHeader(stringResource(Res.string.review_section_tomorrow))
    Text(
        stringResource(Res.string.planner_profile),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight),
    ) {
        DayProfile.entries.forEach { option ->
            FilterChip(
                shape = MaterialTheme.shapes.small,
                selected = option == profile,
                onClick = { onProfile(option) },
                label = { Text(stringResource(option.label())) },
            )
        }
        TextButton(onClick = onOpenPlanner) { Text(stringResource(Res.string.review_open_planner)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Feeling(saved: PlanReview?, onClose: (Int?, String) -> Unit, onSkip: () -> Unit) {
    var rating by rememberSaveable(saved) { mutableStateOf(saved?.rating) }
    var note by rememberSaveable(saved) { mutableStateOf(saved?.note.orEmpty()) }
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
        SectionHeader(stringResource(Res.string.review_section_feeling))
        Text(stringResource(Res.string.review_rating), style = MaterialTheme.typography.bodyMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            for (value in PlanReview.MIN_RATING..PlanReview.MAX_RATING) {
                FilterChip(
                    shape = MaterialTheme.shapes.small,
                    selected = rating == value,
                    onClick = { rating = if (rating == value) null else value },
                    label = { Text(value.toString()) },
                )
            }
        }
        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text(stringResource(Res.string.review_note)) },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.item)) {
            Button(onClick = { onClose(rating, note) }) { Text(stringResource(Res.string.review_close)) }
            if (saved == null) OutlinedButton(onClick = onSkip) { Text(stringResource(Res.string.review_skip)) }
        }
    }
}
