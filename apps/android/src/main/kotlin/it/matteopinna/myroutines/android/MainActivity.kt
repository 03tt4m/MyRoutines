package it.matteopinna.myroutines.android

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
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
import androidx.lifecycle.lifecycleScope
import it.matteopinna.myroutines.android.quick.QuickIntents
import it.matteopinna.myroutines.android.shortcut.ShortcutBuilderActivity
import it.matteopinna.myroutines.app.App
import it.matteopinna.myroutines.app.AppInfo
import it.matteopinna.myroutines.core.lock.AppLockController
import it.matteopinna.myroutines.core.lock.AppLockRepository
import it.matteopinna.myroutines.designsystem.theme.PlatformStyle
import it.matteopinna.myroutines.feature.timer.domain.TimerRepository
import it.matteopinna.myroutines.feature.timer.platform.TimerSurface
import it.matteopinna.myroutines.notifications.domain.LinkTarget
import it.matteopinna.myroutines.notifications.domain.ReminderRepository
import it.matteopinna.myroutines.notifications.engine.NotificationActions
import it.matteopinna.myroutines.notifications.engine.NotificationLinks
import it.matteopinna.myroutines.notifications.engine.OpenRequest
import it.matteopinna.myroutines.notifications.platform.AndroidNotificationPoster
import it.matteopinna.myroutines.sync.calendar.CalendarCoordinator
import it.matteopinna.myroutines.sync.engine.SyncCoordinator
import it.matteopinna.myroutines.sync.tasks.TasksCoordinator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform

class MainActivity : ComponentActivity() {
    private val lock by lazy { KoinPlatform.getKoin().get<AppLockController>() }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val versionName = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
        val fileTransfer = AndroidFileTransfer(this)
        openTappedNotification(intent)
        openRequestedSection(intent)
        hidePreviewWhenLocked()
        val authenticator = AndroidDeviceAuthenticator(this)
        setContent {
            NotificationPermission()
            App(
                style = PlatformStyle.MOBILE,
                appInfo = AppInfo(versionName),
                fileTransfer = fileTransfer,
                homeShortcuts = { startActivity(Intent(this, ShortcutBuilderActivity::class.java)) },
                authenticator = authenticator,
                language = AndroidLanguageSwitcher(this),
                systemPermissions = ::openSystemSettings,
                devicePermissions = AndroidDevicePermissions(this),
            )
        }
    }

    override fun onStart() {
        super.onStart()
        lock.returned()
    }

    override fun onStop() {
        // A rotation is not leaving the app.
        if (!isChangingConfigurations) lock.left()
        super.onStop()
    }

    /** With the lock on, the list of recent apps does not show a picture of the screen. */
    private fun hidePreviewWhenLocked() {
        lifecycleScope.launch {
            KoinPlatform.getKoin().get<AppLockRepository>().observe().collect {
                setRecentsScreenshotEnabled(!it.enabled)
            }
        }
    }

    private fun openSystemSettings() {
        val app = Uri.fromParts("package", packageName, null)
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, app))
    }

    /** Coming back to the app picks up what other devices changed meanwhile. */
    override fun onResume() {
        super.onResume()
        KoinPlatform.getKoin().get<SyncCoordinator>().request()
        KoinPlatform.getKoin().get<CalendarCoordinator>().request()
        KoinPlatform.getKoin().get<TasksCoordinator>().request()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openTappedNotification(intent)
        openRequestedSection(intent)
    }

    /** A tap on a reminder opens what it is about; the extra is removed so a rotation does not repeat it. */
    private fun openTappedNotification(intent: Intent?) {
        val entryId = intent?.getStringExtra(AndroidNotificationPoster.EXTRA_OPEN_ENTRY) ?: return
        intent.removeExtra(AndroidNotificationPoster.EXTRA_OPEN_ENTRY)
        val actions = KoinPlatform.getKoin().get<NotificationActions>()
        lifecycleScope.launch { actions.open(entryId) }
    }

    /** A tile (for example "Attività") asks for a section; the shell turns the request into navigation. */
    private fun openRequestedSection(intent: Intent?) {
        val section = intent?.getStringExtra(QuickIntents.EXTRA_OPEN_SECTION) ?: return
        intent.removeExtra(QuickIntents.EXTRA_OPEN_SECTION)
        val links = KoinPlatform.getKoin().get<NotificationLinks>()
        when (section) {
            QuickIntents.SECTION_TASKS -> links.open(OpenRequest(LinkTarget.TASK, null))
            QuickIntents.SECTION_ROUTINES -> links.open(OpenRequest(LinkTarget.ROUTINE, null))
            QuickIntents.SECTION_CALENDAR -> links.open(OpenRequest(LinkTarget.EVENT, null))
        }
    }
}

/** Asks for notifications at the first start; Android asks only once, so a refusal is explained in the settings. */
@Composable
private fun NotificationPermission() {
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
    val reminderFlow = remember { koin.get<ReminderRepository>().observeAll() }
    val reminders by reminderFlow.collectAsState(initial = emptyList())
    // Asked at the first start: without it no reminder can ever show, and nothing says why.
    val needed = true
    LaunchedEffect(needed) {
        val granted =
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (needed && !granted) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
