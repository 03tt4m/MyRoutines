package it.matteopinna.myroutines.app.features

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import it.matteopinna.myroutines.app.platform.LocalFileTransfer
import it.matteopinna.myroutines.app.resources.Res
import it.matteopinna.myroutines.app.resources.config_apply
import it.matteopinna.myroutines.app.resources.config_close
import it.matteopinna.myroutines.app.resources.config_export
import it.matteopinna.myroutines.app.resources.config_hint
import it.matteopinna.myroutines.app.resources.config_import
import it.matteopinna.myroutines.app.resources.config_preview
import it.matteopinna.myroutines.app.resources.config_title
import it.matteopinna.myroutines.app.resources.config_unreadable
import it.matteopinna.myroutines.app.resources.features_gamification
import it.matteopinna.myroutines.app.resources.features_hint
import it.matteopinna.myroutines.database.export.ConfigExchange
import it.matteopinna.myroutines.designsystem.component.Button
import it.matteopinna.myroutines.designsystem.component.Hint
import it.matteopinna.myroutines.designsystem.component.OutlinedButton
import it.matteopinna.myroutines.designsystem.component.SectionCard
import it.matteopinna.myroutines.designsystem.component.SectionHeader
import it.matteopinna.myroutines.designsystem.component.TextButton
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** Which areas are on, the points, and the configuration file (ADR 0039). */
@Composable
internal fun FeaturesSection() {
    val flags = koinInject<FeatureFlags>()
    val scope = rememberCoroutineScope()
    val off by remember(flags) { flags.observeOff() }.collectAsStateWithLifecycle(emptySet())
    val points by remember(flags) { flags.observeGamification() }.collectAsStateWithLifecycle(false)
    SectionCard {
        Hint(stringResource(Res.string.features_hint))
        Feature.entries.forEach { feature ->
            SwitchRow(stringResource(feature.destinations.first().label), feature !in off) { on ->
                scope.launch { flags.setOn(feature, on) }
            }
        }
        SwitchRow(stringResource(Res.string.features_gamification), points) { on ->
            scope.launch { flags.setGamification(on) }
        }
    }
    ConfigCard()
}

@Composable
private fun ConfigCard() {
    val config = koinInject<ConfigExchange>()
    val transfer = LocalFileTransfer.current
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<Map<String, String>?>(null) }
    var unreadable by remember { mutableStateOf(false) }
    SectionHeader(stringResource(Res.string.config_title))
    SectionCard {
        Hint(stringResource(Res.string.config_hint))
        OutlinedButton(onClick = {
            scope.launch { transfer.save("myroutines-impostazioni.json", "application/json", config.export()) }
        }) { Text(stringResource(Res.string.config_export)) }
        Button(onClick = {
            scope.launch {
                val bytes = transfer.open() ?: return@launch
                pending = config.read(bytes)
                unreadable = pending == null
            }
        }) { Text(stringResource(Res.string.config_import)) }
        if (unreadable) Hint(stringResource(Res.string.config_unreadable))
    }
    pending?.let { values ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(stringResource(Res.string.config_title)) },
            text = { Text(stringResource(Res.string.config_preview, values.size)) },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    scope.launch { config.apply(values) }
                }) { Text(stringResource(Res.string.config_apply)) }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text(stringResource(Res.string.config_close)) }
            },
        )
    }
}
