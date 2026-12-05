package it.matteopinna.myroutines.sync.presentation

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.sync.calendar.CalendarConsent
import it.matteopinna.myroutines.sync.drive.DriveConsent
import it.matteopinna.myroutines.sync.tasks.TasksConsent

/** The platform's consent screen for Calendar: Play services on Android, the browser on Windows. */
@Composable
internal expect fun rememberCalendarConsent(): CalendarConsent

/** The platform's consent screen for Drive backups (ADR 0015). */
@Composable
expect fun rememberDriveConsent(): DriveConsent

/** The platform's consent screen for Google Tasks (ADR 0016). */
@Composable
internal expect fun rememberTasksConsent(): TasksConsent
