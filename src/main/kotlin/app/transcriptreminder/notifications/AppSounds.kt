package app.transcriptreminder.notifications

import java.io.BufferedInputStream
import java.util.concurrent.Executors
import javax.sound.sampled.AudioSystem

interface SoundPlayer {
    fun reminder()
    fun click()
}

object AppSounds : SoundPlayer {
    private val player = Executors.newSingleThreadExecutor { task ->
        Thread(task, "transcript-reminder-audio").apply { isDaemon = true }
    }

    override fun reminder() {
        player.execute {
            repeat(2) { play("reminder.wav") }
        }
    }

    override fun click() {
        player.execute { play("click.wav") }
    }

    private fun play(name: String) {
        try {
            val resource = requireNotNull(javaClass.getResourceAsStream("/sounds/$name"))
            BufferedInputStream(resource).use { input ->
                AudioSystem.getAudioInputStream(input).use { audio ->
                    AudioSystem.getClip().use { clip ->
                        clip.open(audio)
                        clip.start()
                        Thread.sleep(clip.microsecondLength / 1_000 + 25)
                    }
                }
            }
        } catch (_: Exception) {
            // Sound is optional; a missing audio device must not interrupt a meeting reminder.
        } catch (_: LinkageError) {
            // Some packaged runtimes may not provide a Java Sound mixer.
        }
    }
}
