package it.matteopinna.myroutines.designsystem.component

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.staticCompositionLocalOf

/** One snackbar host for the whole app, provided by the shell, so any screen can offer "Annulla". */
val LocalSnackbarHostState = staticCompositionLocalOf { SnackbarHostState() }
