package it.matteopinna.myroutines.sync.presentation

import androidx.compose.runtime.Composable
import it.matteopinna.myroutines.sync.auth.GoogleSignIn
import it.matteopinna.myroutines.sync.config.SyncConfig

/** The platform's Google flow: Credential Manager on Android, the browser with a loopback redirect on Windows. */
@Composable
internal expect fun rememberGoogleSignIn(config: SyncConfig): GoogleSignIn
