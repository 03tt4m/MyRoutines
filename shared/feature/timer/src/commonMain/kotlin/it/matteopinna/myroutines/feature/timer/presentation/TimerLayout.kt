package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.designsystem.component.PageHeader
import it.matteopinna.myroutines.designsystem.theme.AppTheme

private val TWO_PANES_FROM = 1000.dp

/** Wide windows show timer and ledger side by side; narrow ones stack them. */
@Composable
internal fun TimerLayout(
    title: String,
    timerPane: @Composable () -> Unit,
    logPane: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = AppTheme.spacing
    BoxWithConstraints(modifier.fillMaxSize()) {
        val twoPanes = maxWidth >= TWO_PANES_FROM
        if (twoPanes) {
            Column(Modifier.fillMaxSize().padding(horizontal = spacing.pageHorizontal)) {
                PageHeader(title = title)
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.sectionGap)) {
                    Column(
                        Modifier.weight(1f).widthIn(max = 620.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
                    ) {
                        timerPane()
                        Spacer(Modifier.height(32.dp))
                    }
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                        logPane()
                        Spacer(Modifier.height(32.dp))
                    }
                }
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.pageHorizontal),
                verticalArrangement = Arrangement.spacedBy(spacing.cardGap),
            ) {
                PageHeader(title = title)
                timerPane()
                logPane()
                Spacer(Modifier.height(96.dp))
            }
        }
    }
}
