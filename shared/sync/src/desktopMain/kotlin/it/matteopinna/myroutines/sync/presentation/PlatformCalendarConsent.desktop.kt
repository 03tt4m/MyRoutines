package it.matteopinna.myroutines.sync.presentation

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.sync.calendar.CalendarConsent
import it.matteopinna.myroutines.sync.drive.DriveConsent
import org.koin.compose.koinInject

@Composable
internal actual fun rememberCalendarConsent(): CalendarConsent = koinInject()

@Composable
actual fun rememberDriveConsent(): DriveConsent = koinInject()
