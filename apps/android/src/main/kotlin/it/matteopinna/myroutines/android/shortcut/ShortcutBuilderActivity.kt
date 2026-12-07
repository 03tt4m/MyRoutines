package it.matteopinna.myroutines.android.shortcut

import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import it.matteopinna.myroutines.android.R
import it.matteopinna.myroutines.android.quick.Choice
import it.matteopinna.myroutines.android.quick.ChoiceList
import it.matteopinna.myroutines.android.quick.QuickActions
import it.matteopinna.myroutines.android.quick.toast
import it.matteopinna.myroutines.designsystem.theme.MyRoutinesTheme
import it.matteopinna.myroutines.designsystem.theme.PlatformStyle
import org.koin.mp.KoinPlatform

/**
 * Builds a shortcut the user names: from the settings of the app, which asks the launcher to pin it, or
 * from the launcher's own list of shortcuts, which gets it back as the result. The launcher keeps it.
 */
class ShortcutBuilderActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        setContent { MyRoutinesTheme(style = PlatformStyle.MOBILE) { Builder() } }
    }

    @Composable
    private fun Builder() {
        val actions = remember { KoinPlatform.getKoin().get<QuickActions>() }
        val presets by remember { actions.observePresets(limit = Int.MAX_VALUE) }.collectAsState(emptyList())
        val choices = shortcutChoices(this, presets)
        var key by rememberSaveable { mutableStateOf<String?>(null) }
        var typedName by rememberSaveable { mutableStateOf<String?>(null) }
        val choice = choices.firstOrNull { it.key == key }
        val name = typedName ?: choice?.label.orEmpty()
        AlertDialog(
            onDismissRequest = ::finish,
            title = { Text(stringResource(R.string.shortcut_new_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { typedName = it },
                        label = { Text(stringResource(R.string.shortcut_new_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ChoiceList(choices.map { Choice<String?>(it.key, it.label) }, key, onSelected = { key = it })
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { choice?.let { create(it, name.trim()) } },
                    enabled = choice != null && name.isNotBlank(),
                ) { Text(stringResource(R.string.shortcut_new_add)) }
            },
            dismissButton = { TextButton(onClick = ::finish) { Text(stringResource(R.string.cancel)) } },
        )
    }

    private fun create(choice: ShortcutChoice, name: String) {
        val manager = getSystemService(ShortcutManager::class.java)
        // The name is part of the id: the same action under two names is two shortcuts.
        val info =
            ShortcutInfo
                .Builder(this, "user-${choice.key}-${name.hashCode()}")
                .setShortLabel(name)
                .setLongLabel(name)
                .setIcon(Icon.createWithResource(this, choice.icon))
                .setIntent(choice.intent)
                .build()
        when {
            intent.action == Intent.ACTION_CREATE_SHORTCUT -> {
                setResult(RESULT_OK, manager.createShortcutResultIntent(info))
            }

            manager.isRequestPinShortcutSupported -> {
                manager.requestPinShortcut(info, null)
            }

            else -> {
                applicationContext.toast(R.string.shortcut_new_unsupported)
            }
        }
        finish()
    }
}
