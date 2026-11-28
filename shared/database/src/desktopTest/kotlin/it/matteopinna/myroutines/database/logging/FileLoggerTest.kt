package it.matteopinna.myroutines.database.logging

import it.matteopinna.myroutines.core.logging.LogLevel
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FileLoggerTest {
    private val directory = Files.createTempDirectory("myroutines-log").toFile()

    @Test
    fun linesAtOrAboveTheLevelAreKeptAndExported() {
        val logger = FileLogger(directory, minLevel = LogLevel.INFO)
        logger.debug("Sync", "hidden detail")
        logger.warn("Sync", "quota reached", IllegalStateException("429"))
        val text = logger.recentText()
        assertTrue("W/Sync: quota reached" in text, text)
        assertTrue("IllegalStateException: 429" in text, text)
        assertFalse("hidden detail" in text)
    }

    @Test
    fun theLogRotatesInsteadOfGrowingWithoutBound() {
        val logger = FileLogger(directory, maxBytes = 200)
        repeat(20) { logger.info("Timer", "line number $it with some padding") }
        val total = directory.listFiles().orEmpty().sumOf { it.length() }
        assertTrue(total <= 2 * 200 + 100, "total=$total")
        assertTrue("line number 19" in logger.recentText())
    }
}
