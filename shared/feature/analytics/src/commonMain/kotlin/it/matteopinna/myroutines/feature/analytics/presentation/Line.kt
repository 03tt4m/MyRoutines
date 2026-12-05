package it.matteopinna.myroutines.feature.analytics.presentation

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.feature.analytics.domain.Report
import it.matteopinna.myroutines.feature.analytics.resources.Res
import it.matteopinna.myroutines.feature.analytics.resources.reviews_rating
import it.matteopinna.myroutines.feature.analytics.resources.reviews_row
import it.matteopinna.myroutines.feature.analytics.resources.section_reviews
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ReviewsSection(report: Report) {
    SectionHeader(stringResource(Res.string.section_reviews))
    val reviews = report.reviews
    Card {
        Text(
            stringResource(Res.string.reviews_row, reviews.closedDays, reviews.skippedDays),
            style = MaterialTheme.typography.bodyMedium,
        )
        reviews.averageRatingTenths?.let {
            Text(stringResource(Res.string.reviews_rating, tenthsText(it)), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
internal fun Line(title: String, detail: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            detail,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}
