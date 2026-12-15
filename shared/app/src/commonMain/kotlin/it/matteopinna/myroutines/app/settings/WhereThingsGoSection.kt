package it.matteopinna.myroutines.app.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.where_endday_body
import it.matteopinna.myroutines.app.resources.where_endday_head
import it.matteopinna.myroutines.app.resources.where_events_body
import it.matteopinna.myroutines.app.resources.where_events_head
import it.matteopinna.myroutines.app.resources.where_offline_body
import it.matteopinna.myroutines.app.resources.where_offline_head
import it.matteopinna.myroutines.app.resources.where_planned_body
import it.matteopinna.myroutines.app.resources.where_planned_head
import it.matteopinna.myroutines.app.resources.where_series_body
import it.matteopinna.myroutines.app.resources.where_series_head
import it.matteopinna.myroutines.app.resources.where_tasks_body
import it.matteopinna.myroutines.app.resources.where_tasks_head
import it.matteopinna.myroutines.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val RULES: List<Pair<StringResource, StringResource>> =
    listOf(
        Res.string.where_tasks_head to Res.string.where_tasks_body,
        Res.string.where_planned_head to Res.string.where_planned_body,
        Res.string.where_endday_head to Res.string.where_endday_body,
        Res.string.where_series_head to Res.string.where_series_body,
        Res.string.where_events_head to Res.string.where_events_body,
        Res.string.where_offline_head to Res.string.where_offline_body,
    )

/** Plain-language rules for what the app keeps, what goes to Google Calendar and what to Google Tasks. */
@Composable
internal fun WhereThingsGoSection() {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.group)) {
        RULES.forEach { (head, body) ->
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.tight)) {
                Text(stringResource(head), style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
