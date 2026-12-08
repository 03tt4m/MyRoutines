package it.matteopinna.myroutines.android

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import it.matteopinna.myroutines.app.platform.DevicePermission
import it.matteopinna.myroutines.app.platform.DevicePermissions

private const val INTRO_KEY = "intro_done"

class AndroidDevicePermissions(
    private val activity: Activity,
) : DevicePermissions {
    private val store = activity.getSharedPreferences("permissions", Context.MODE_PRIVATE)

    override fun isGranted(permission: DevicePermission): Boolean =
        when (permission) {
            DevicePermission.NOTIFICATIONS -> {
                activity.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            }

            DevicePermission.EXACT_ALARMS -> {
                activity.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
            }

            DevicePermission.BATTERY -> {
                activity.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(activity.packageName)
            }
        }

    override fun open(permission: DevicePermission) {
        val intent =
            when (permission) {
                DevicePermission.NOTIFICATIONS -> {
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, activity.packageName)
                }

                // USE_EXACT_ALARM is granted at install and has no switch of its own: the app page is the place.
                DevicePermission.EXACT_ALARMS -> {
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", activity.packageName, null),
                    )
                }

                DevicePermission.BATTERY -> {
                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                }
            }
        activity.startActivity(intent)
    }

    override val introPending: Boolean get() = !store.getBoolean(INTRO_KEY, false)

    override fun introDone() {
        store.edit().putBoolean(INTRO_KEY, true).apply()
    }
}
