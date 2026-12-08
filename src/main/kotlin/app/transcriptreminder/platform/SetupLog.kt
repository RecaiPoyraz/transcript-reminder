package app.transcriptreminder.platform

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption.APPEND
import java.time.Instant

internal object SetupLog {
    private val path = System.getenv("TRANSCRIPT_REMINDER_SETUP_LOG")?.let {
        runCatching { Path.of(it) }.getOrNull()
    }

    @Synchronized
    fun write(message: String) {
        val target = path ?: return
        runCatching {
            Files.writeString(target, "${Instant.now()} [app] $message\n", APPEND)
        }
    }
}
