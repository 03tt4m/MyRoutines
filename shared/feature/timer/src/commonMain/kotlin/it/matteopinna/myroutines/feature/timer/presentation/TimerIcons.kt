package it.matteopinna.myroutines.feature.timer.presentation

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Material Rounded "pause" and "stop". They are not in material-icons-core, and the extended set
 * would add megabytes to the desktop build for two glyphs.
 */
internal object TimerIcons {
    val Pause: ImageVector by lazy {
        icon(
            "Pause",
            "M8,19c1.1,0 2,-0.9 2,-2V7c0,-1.1 -0.9,-2 -2,-2s-2,0.9 -2,2v10c0,1.1 0.9,2 2,2z" +
                "M14,7v10c0,1.1 0.9,2 2,2s2,-0.9 2,-2V7c0,-1.1 -0.9,-2 -2,-2s-2,0.9 -2,2z",
        )
    }

    val Stop: ImageVector by lazy {
        icon("Stop", "M8,6h8c1.1,0 2,0.9 2,2v8c0,1.1 -0.9,2 -2,2H8c-1.1,0 -2,-0.9 -2,-2V8c0,-1.1 0.9,-2 2,-2z")
    }

    private fun icon(name: String, path: String): ImageVector =
        ImageVector
            .Builder(
                name = "Rounded.$name",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).addPath(pathData = addPathNodes(path), fill = SolidColor(Color.Black))
            .build()
}
