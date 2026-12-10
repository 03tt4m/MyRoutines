package it.matteopinna.myroutines.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.app.lock.LocalDeviceAuthenticator
import it.matteopinna.myroutines.app.lock.LockGate
import it.matteopinna.myroutines.app.platform.DevicePermissions
import it.matteopinna.myroutines.app.platform.FileTransfer
import it.matteopinna.myroutines.app.platform.HomeShortcuts
import it.matteopinna.myroutines.app.platform.LocalDevicePermissions
import it.matteopinna.myroutines.app.platform.LocalFileTransfer
import it.matteopinna.myroutines.app.platform.LocalHomeShortcuts
import it.matteopinna.myroutines.app.privacy.LocalSystemPermissions
import it.matteopinna.myroutines.app.settings.AppViewModel
import it.matteopinna.myroutines.app.settings.AppearanceSettings
import it.matteopinna.myroutines.app.settings.LocalLanguageSwitcher
import it.matteopinna.myroutines.app.settings.PermissionsIntro
import it.matteopinna.myroutines.app.settings.rememberScheduledDark
import it.matteopinna.myroutines.app.shell.AppShell
import it.matteopinna.myroutines.app.windows.LocalWindowsIntegration
import it.matteopinna.myroutines.app.windows.WindowsIntegration
import it.matteopinna.myroutines.core.i18n.LanguageSwitcher
import it.matteopinna.myroutines.core.lock.DeviceAuthenticator
import it.matteopinna.myroutines.core.work.LateTaskSource
import it.matteopinna.myroutines.designsystem.component.LocalLateTasks
import it.matteopinna.myroutines.designsystem.theme.MyRoutinesTheme
import it.matteopinna.myroutines.designsystem.theme.PlatformStyle
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/** Root composable shared by Android and Windows. Koin must already be started by the platform. */
@Composable
fun App(
    style: PlatformStyle,
    appInfo: AppInfo,
    fileTransfer: FileTransfer,
    windows: WindowsIntegration? = null,
    homeShortcuts: HomeShortcuts? = null,
    authenticator: DeviceAuthenticator? = null,
    language: LanguageSwitcher? = null,
    systemPermissions: (() -> Unit)? = null,
    devicePermissions: DevicePermissions? = null,
) {
    val viewModel = koinViewModel<AppViewModel>()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val appearance = settings?.appearance ?: AppearanceSettings()
    val scheduledDark = rememberScheduledDark(appearance.lightFrom, appearance.lightTo)

    MyRoutinesTheme(
        style = style,
        themeMode = appearance.themeMode,
        amoled = appearance.amoled,
        density = appearance.density,
        reducedMotion = appearance.reducedMotion,
        accent = appearance.accent?.color,
        textSize = appearance.textSize,
        scheduledDark = scheduledDark,
    ) {
        CompositionLocalProvider(
            LocalFileTransfer provides fileTransfer,
            LocalWindowsIntegration provides windows,
            LocalHomeShortcuts provides homeShortcuts,
            LocalDeviceAuthenticator provides authenticator,
            LocalLanguageSwitcher provides language,
            LocalSystemPermissions provides systemPermissions,
            LocalDevicePermissions provides devicePermissions,
            LocalLateTasks provides lateTasks(),
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                // The start page depends on stored settings, so the shell waits for them (a few milliseconds).
                settings?.let { loaded ->
                    // Only a phone asks at once: on Windows the app may start hidden in the tray.
                    LockGate(promptAtOnce = style == PlatformStyle.MOBILE) {
                        AppShell(appInfo = appInfo, settings = loaded, actions = viewModel)
                        PermissionsIntro()
                    }
                }
            }
        }
    }
}

@Composable
private fun lateTasks(): Set<String> {
    val source = koinInject<LateTaskSource>()
    val late by remember(source) { source.observe() }.collectAsStateWithLifecycle(emptySet())
    return late
}
