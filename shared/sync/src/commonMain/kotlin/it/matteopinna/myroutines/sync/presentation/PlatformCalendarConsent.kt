package it.matteopinna.myroutines.sync.presentation

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.sync.calendar.CalendarConsent

/** The platform's consent screen for Calendar: Play services on Android, the browser on Windows. */
@Composable
internal expect fun rememberCalendarConsent(): CalendarConsent
