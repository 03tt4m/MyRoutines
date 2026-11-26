package it.matteopinna.myroutines.android

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import it.matteopinna.myroutines.app.App
import it.matteopinna.myroutines.app.AppInfo
import it.matteopinna.myroutines.designsystem.theme.PlatformStyle
import it.matteopinna.myroutines.feature.timer.domain.TimerRepository
import it.matteopinna.myroutines.feature.timer.platform.TimerSurface
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val versionName = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
        val fileTransfer = AndroidFileTransfer(this)
        setContent {
            NotificationPermissionForTimer()
            App(style = PlatformStyle.MOBILE, appInfo = AppInfo(versionName), fileTransfer = fileTransfer)
        }
    }
}

/** Asks for notifications the first time a timer runs, when the user can see why. */
@Composable
private fun NotificationPermissionForTimer() {
    val context = LocalContext.current
    val koin = remember { KoinPlatform.getKoin() }
    val timer = remember { koin.get<TimerRepository>() }
    val scope = rememberCoroutineScope()
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) scope.launch { koin.get<TimerSurface>().show(timer.observeActive().first()) }
        }
    val activeTimer = remember { timer.observeActive() }
    val active by activeTimer.collectAsState(initial = null)
    val hasActiveTimer = active != null
    LaunchedEffect(hasActiveTimer) {
        val granted =
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (hasActiveTimer && !granted) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
