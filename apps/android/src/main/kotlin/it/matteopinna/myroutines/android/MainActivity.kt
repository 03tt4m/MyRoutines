package it.matteopinna.myroutines.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import it.matteopinna.myroutines.app.App
import it.matteopinna.myroutines.app.AppInfo
import it.matteopinna.myroutines.designsystem.theme.PlatformStyle

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val versionName = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
        setContent {
            App(style = PlatformStyle.MOBILE, appInfo = AppInfo(versionName))
        }
    }
}
