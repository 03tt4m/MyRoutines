package it.matteopinna.myroutines.app.settings

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import it.matteopinna.myroutines.app.platform.DevicePermission
import it.matteopinna.myroutines.app.platform.LocalDevicePermissions
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.permission_intro_later
import it.matteopinna.myroutines.app.resources.permission_intro_text
import it.matteopinna.myroutines.app.resources.permission_intro_title
import it.matteopinna.myroutines.app.resources.permission_open
import it.matteopinna.myroutines.designsystem.component.TextButton
import org.jetbrains.compose.resources.stringResource

/** Explains once, at the first start, why notifications matter and leads to the system screen. */
@Composable
internal fun PermissionsIntro() {
    val permissions = LocalDevicePermissions.current ?: return
    var show by remember {
        mutableStateOf(permissions.introPending && !permissions.isGranted(DevicePermission.NOTIFICATIONS))
    }
    if (!show) return
    val close = {
        permissions.introDone()
        show = false
    }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(stringResource(Res.string.permission_intro_title)) },
        text = { Text(stringResource(Res.string.permission_intro_text)) },
        confirmButton = {
            TextButton(onClick = {
                close()
                permissions.open(DevicePermission.NOTIFICATIONS)
            }) { Text(stringResource(Res.string.permission_open)) }
        },
        dismissButton = { TextButton(onClick = close) { Text(stringResource(Res.string.permission_intro_later)) } },
    )
}
