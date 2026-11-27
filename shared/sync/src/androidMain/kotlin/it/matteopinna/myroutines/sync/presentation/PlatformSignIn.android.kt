package it.matteopinna.myroutines.sync.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import it.matteopinna.myroutines.sync.auth.AndroidGoogleSignIn
import it.matteopinna.myroutines.sync.auth.GoogleSignIn
import it.matteopinna.myroutines.sync.config.SyncConfig

@Composable
internal actual fun rememberGoogleSignIn(config: SyncConfig): GoogleSignIn {
    // Credential Manager shows its sheet over an Activity: the composition's context is the one to use.
    val context = LocalContext.current
    return remember(context, config) { AndroidGoogleSignIn(context, config) }
}
