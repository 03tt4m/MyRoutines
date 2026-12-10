package it.matteopinna.myroutines.core.calendar

/** The colours offered for a label: Google takes any, these are enough to tell categories apart. */
object CalendarLabelPalette {
    val colors: List<Int> =
        listOf(
            0xAD1457,
            0xD50000,
            0xE67C73,
            0xF4511E,
            0xEF6C00,
            0xF09300,
            0xF6BF26,
            0xE4C441,
            0xC0CA33,
            0x7CB342,
            0x33B679,
            0x0B8043,
            0x009688,
            0x039BE5,
            0x4285F4,
            0x3F51B5,
            0x7986CB,
            0xB39DDB,
            0x9E69AF,
            0x8E24AA,
            0x795548,
            0x616161,
            0xA79B8E,
            0xD81B60,
        ).map { OPAQUE or it }

    private const val OPAQUE = 0xFF000000.toInt()
}
