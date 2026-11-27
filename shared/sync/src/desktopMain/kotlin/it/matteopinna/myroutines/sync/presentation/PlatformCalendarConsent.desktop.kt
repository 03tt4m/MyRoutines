package it.matteopinna.myroutines.sync.presentation

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.sync.calendar.CalendarConsent
import org.koin.compose.koinInject

@Composable
internal actual fun rememberCalendarConsent(): CalendarConsent = koinInject()
