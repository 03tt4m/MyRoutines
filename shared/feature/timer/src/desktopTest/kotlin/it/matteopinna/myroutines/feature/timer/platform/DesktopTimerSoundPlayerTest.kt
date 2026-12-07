package it.matteopinna.myroutines.feature.timer.platform

import it.matteopinna.myroutines.feature.timer.domain.TimerSoundPlayer
import kotlinx.coroutines.test.runTest
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import javax.sound.sampled.AudioFileFormat
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioInputStream
import javax.sound.sampled.AudioSystem
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DesktopTimerSoundPlayerTest {
    private val directory = Files.createTempDirectory("sound").toFile()
    private val player = DesktopTimerSoundPlayer(directory)

    @AfterTest
    fun cleanUp() {
        directory.deleteRecursively()
    }

    private fun wav(): ByteArray {
        val format = AudioFormat(8000f, 16, 1, true, false)
        val out = ByteArrayOutputStream()
        val stream = AudioInputStream(ByteArrayInputStream(ByteArray(800)), format, 400)
        AudioSystem.write(stream, AudioFileFormat.Type.WAVE, out)
        return out.toByteArray()
    }

    @Test
    fun keepsAReadableFileAndRemovesIt() =
        runTest {
            assertTrue(player.import(wav()))
            assertTrue(player.hasCustom())

            player.removeCustom()

            assertFalse(player.hasCustom())
        }

    @Test
    fun refusesWhatIsNotAudioOrTooBigAndKeepsThePreviousFile() =
        runTest {
            player.import(wav())

            assertFalse(player.import(ByteArray(0)))
            assertFalse(player.import("non è un suono".encodeToByteArray()))
            assertFalse(player.import(ByteArray(TimerSoundPlayer.MAX_BYTES + 1)))

            assertTrue(player.hasCustom())
        }
}
