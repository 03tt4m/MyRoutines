package it.matteopinna.myroutines.sync.presentation

import androidx.compose.runtime.Composable

@Composable
internal fun CopyDevicesSection(
    state: CopyState,
    viewModel: GoogleCopyViewModel,
    showTimeout: Boolean = true,
    tasksOnly: Boolean = false,
) {
    if (state.devices.isEmpty()) return
    CopyDevicesCard(
        state,
        onTimeout = viewModel::setTimeout,
        onDeviceExcluded = viewModel::setDeviceExcluded,
        showTimeout = showTimeout,
        tasksOnly = tasksOnly,
    )
}
