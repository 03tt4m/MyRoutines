package it.matteopinna.myroutines.designsystem.theme

import androidx.compose.ui.graphics.Color

/** How many colours categories, tags and projects can choose from. */
val LABEL_COLOR_COUNT: Int get() = Palette.chart.size

/** The colour of a category, tag or project: the chart palette, so it matches in lists and charts. */
fun labelColor(index: Int): Color = Palette.chart[index.mod(Palette.chart.size)]
