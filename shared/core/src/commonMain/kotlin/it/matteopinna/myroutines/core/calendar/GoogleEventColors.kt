package it.matteopinna.myroutines.core.calendar

import kotlin.math.sqrt

/** One of the eleven colours Google Calendar gives an event ([id] is its colorId, "1" to "11"). */
data class GoogleEventColor(
    val id: String,
    val argb: Int,
    /** The name Google Calendar shows for it, in Italian. */
    val name: String,
)

/**
 * The event palette of Google Calendar, with the colours as the Google Calendar app shows them. The API
 * cannot read or set the free colours the website offers: an event only ever has one of these or its
 * calendar's colour.
 */
object GoogleEventColors {
    /** In the order Google Calendar offers them. */
    val all: List<GoogleEventColor> =
        listOf(
            GoogleEventColor("11", 0xFFD50000.toInt(), "Pomodoro"),
            GoogleEventColor("4", 0xFFE67C73.toInt(), "Fenicottero"),
            GoogleEventColor("6", 0xFFF4511E.toInt(), "Mandarino"),
            GoogleEventColor("5", 0xFFF6BF26.toInt(), "Banana"),
            GoogleEventColor("2", 0xFF33B679.toInt(), "Salvia"),
            GoogleEventColor("10", 0xFF0B8043.toInt(), "Basilico"),
            GoogleEventColor("7", 0xFF039BE5.toInt(), "Pavone"),
            GoogleEventColor("9", 0xFF3F51B5.toInt(), "Mirtillo"),
            GoogleEventColor("1", 0xFF7986CB.toInt(), "Lavanda"),
            GoogleEventColor("3", 0xFF8E24AA.toInt(), "Uva"),
            GoogleEventColor("8", 0xFF616161.toInt(), "Grafite"),
        )

    fun byId(id: String?): GoogleEventColor? = all.firstOrNull { it.id == id }

    /** The colour of a colorId, or 0 when the event takes its calendar's colour. */
    fun argbOf(id: String?): Int = byId(id)?.argb ?: 0

    /** The palette colour closest to [argb], by perceived difference. */
    fun nearest(argb: Int): GoogleEventColor = all.minBy { distance(it.argb, argb) }

    /** The colorId to send for an app colour: null for "calendar colour" (0), else the closest of the eleven. */
    fun idFor(argb: Int): String? = if (argb == 0) null else nearest(argb).id

    /** "Redmean" distance: cheap and close enough to what the eye sees for picking one of eleven colours. */
    private fun distance(a: Int, b: Int): Double {
        val redMean = (channel(a, RED_SHIFT) + channel(b, RED_SHIFT)) / 2.0
        val dr = (channel(a, RED_SHIFT) - channel(b, RED_SHIFT)).toDouble()
        val dg = (channel(a, GREEN_SHIFT) - channel(b, GREEN_SHIFT)).toDouble()
        val db = (channel(a, BLUE_SHIFT) - channel(b, BLUE_SHIFT)).toDouble()
        val redWeight = RED_BASE + redMean / CHANNEL_RANGE
        val blueWeight = BLUE_BASE + (MAX_CHANNEL - redMean) / CHANNEL_RANGE
        return sqrt(redWeight * dr * dr + GREEN_WEIGHT * dg * dg + blueWeight * db * db)
    }

    private fun channel(argb: Int, shift: Int): Int = (argb shr shift) and CHANNEL_MASK

    private const val RED_SHIFT = 16
    private const val GREEN_SHIFT = 8
    private const val BLUE_SHIFT = 0
    private const val CHANNEL_MASK = 0xFF
    private const val RED_BASE = 2.0
    private const val BLUE_BASE = 2.0
    private const val GREEN_WEIGHT = 4.0
    private const val CHANNEL_RANGE = 256.0
    private const val MAX_CHANNEL = 255.0
}
