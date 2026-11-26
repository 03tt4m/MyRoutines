package it.matteopinna.myroutines.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.app.platform.FileTransfer
import it.matteopinna.myroutines.app.platform.LocalFileTransfer
import it.matteopinna.myroutines.app.settings.AppViewModel
import it.matteopinna.myroutines.app.shell.AppShell
import it.matteopinna.myroutines.designsystem.theme.MyRoutinesTheme
import it.matteopinna.myroutines.designsystem.theme.PlatformStyle
import org.koin.compose.viewmodel.koinViewModel

/** Root composable shared by Android and Windows. Koin must already be started by the platform. */
@Composable
fun App(style: PlatformStyle, appInfo: AppInfo, fileTransfer: FileTransfer) {
    val viewModel = koinViewModel<AppViewModel>()
    val appearance by viewModel.appearance.collectAsStateWithLifecycle()

    MyRoutinesTheme(style = style, themeMode = appearance.themeMode, amoled = appearance.amoled) {
        CompositionLocalProvider(LocalFileTransfer provides fileTransfer) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                AppShell(
                    appInfo = appInfo,
                    appearance = appearance,
                    onThemeModeSelected = viewModel::onThemeModeSelected,
                    onAmoledChanged = viewModel::onAmoledChanged,
                )
            }
        }
    }
}
