package it.matteopinna.myroutines.sync.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.ktor.client.HttpClient
import it.matteopinna.myroutines.sync.auth.DesktopGoogleSignIn
import it.matteopinna.myroutines.sync.auth.GoogleSignIn
import it.matteopinna.myroutines.sync.config.SyncConfig
import org.koin.compose.koinInject

@Composable
internal actual fun rememberGoogleSignIn(config: SyncConfig): GoogleSignIn {
    val http = koinInject<HttpClient>()
    return remember(http, config) { DesktopGoogleSignIn(http, config) }
}
