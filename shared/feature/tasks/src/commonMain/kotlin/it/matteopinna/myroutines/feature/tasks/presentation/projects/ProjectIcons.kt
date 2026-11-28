package it.matteopinna.myroutines.feature.tasks.presentation.projects

import androidx.compose.material.icons.materialIcon
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes

/** Material Rounded icons the core set lacks, drawn from their 24dp path data. */
internal object ProjectIcons {
    val Flag: ImageVector by lazy {
        icon(
            "Rounded.Flag",
            "M14.4 6l-.24-1.2c-.09-.46-.5-.8-.98-.8H6c-.55 0-1 .45-1 1v15c0 .55.45 1 1 1s1-.45 1-1v-6h5.6l.24 1.2" +
                "c.09.47.5.8.98.8H19c.55 0 1-.45 1-1V7c0-.55-.45-1-1-1h-4.6z",
        )
    }

    val Link: ImageVector by lazy {
        icon(
            "Rounded.Link",
            "M17 7h-3c-.55 0-1 .45-1 1s.45 1 1 1h3c1.65 0 3 1.35 3 3s-1.35 3-3 3h-3c-.55 0-1 .45-1 1s.45 1 1 1h3" +
                "c2.76 0 5-2.24 5-5s-2.24-5-5-5zm-9 5c0 .55.45 1 1 1h6c.55 0 1-.45 1-1s-.45-1-1-1H9c-.55 0-1 .45-1 1z" +
                "m2 3H7c-1.65 0-3-1.35-3-3s1.35-3 3-3h3c.55 0 1-.45 1-1s-.45-1-1-1H7c-2.76 0-5 2.24-5 5s2.24 5 5 5h3" +
                "c.55 0 1-.45 1-1s-.45-1-1-1z",
        )
    }

    val Folder: ImageVector by lazy {
        icon(
            "Rounded.Folder",
            "M10.59 4.59C10.21 4.21 9.7 4 9.17 4H4c-1.1 0-1.99.9-1.99 2L2 18c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V8" +
                "c0-1.1-.9-2-2-2h-8l-1.41-1.41z",
        )
    }

    private fun icon(name: String, pathData: String): ImageVector =
        materialIcon(name = name) { addPath(pathData = addPathNodes(pathData), fill = SolidColor(Color.Black)) }
}
