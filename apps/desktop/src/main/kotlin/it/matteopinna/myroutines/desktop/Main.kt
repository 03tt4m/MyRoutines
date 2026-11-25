package it.matteopinna.myroutines.desktop

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import it.matteopinna.myroutines.app.App
import it.matteopinna.myroutines.app.AppInfo
import it.matteopinna.myroutines.app.di.sharedModules
import it.matteopinna.myroutines.database.di.desktopDatabaseModule
import it.matteopinna.myroutines.designsystem.theme.PlatformStyle
import org.koin.core.context.startKoin
import java.awt.Dimension

fun main() {
    val dataDirectory = DesktopPaths.dataDirectory()
    startKoin { modules(sharedModules + desktopDatabaseModule(dataDirectory)) }
    val appInfo = AppInfo(versionName = System.getProperty("myroutines.version") ?: "dev")

    application {
        val windowState = rememberWindowState(width = 1280.dp, height = 820.dp)
        Window(onCloseRequest = ::exitApplication, title = "MyRoutines", state = windowState) {
            window.minimumSize = Dimension(MIN_WIDTH_PX, MIN_HEIGHT_PX)
            App(style = PlatformStyle.DESKTOP, appInfo = appInfo)
        }
    }
}

private const val MIN_WIDTH_PX = 480
private const val MIN_HEIGHT_PX = 560
