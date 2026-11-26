package it.matteopinna.myroutines.feature.analytics.presentation

import androidx.compose.material.icons.materialIcon
import androidx.compose.material.icons.materialPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder

/** Material Rounded "bar_chart", which the core icon set lacks. */
val StatisticsIcon: ImageVector by lazy {
    materialIcon(name = "Rounded.BarChart") {
        materialPath {
            bar(x = 6f, top = 11f, bottom = 20f)
            bar(x = 11f, top = 4f, bottom = 20f)
            bar(x = 16f, top = 14f, bottom = 20f)
        }
    }
}

/** A 2-wide bar with round ends, from [top] to [bottom]. */
private fun PathBuilder.bar(x: Float, top: Float, bottom: Float) {
    moveTo(x, top + 1f)
    arcTo(1f, 1f, 0f, false, true, x + 2f, top + 1f)
    lineTo(x + 2f, bottom - 1f)
    arcTo(1f, 1f, 0f, false, true, x, bottom - 1f)
    close()
}
