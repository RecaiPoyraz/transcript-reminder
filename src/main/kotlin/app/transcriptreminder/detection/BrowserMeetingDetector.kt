package app.transcriptreminder.detection

import app.transcriptreminder.model.DetectionSample
import java.io.IOException
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.nio.file.attribute.BasicFileAttributes

class BrowserMeetingDetector(
    private val sessions: Path = BrowserHostRegistration.sessions,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) : MeetingDetector {
    override fun sample(): DetectionSample {
        val now = nowMillis()
        try {
            Files.newDirectoryStream(sessions, "session-*.active").use { entries ->
                for (marker in entries) {
                    try {
                        val attrs = Files.readAttributes(marker, BasicFileAttributes::class.java, NOFOLLOW_LINKS)
                        if (!attrs.isRegularFile) continue
                        val age = now - attrs.lastModifiedTime().toMillis()
                        // The content script's background worker sends a heartbeat every five seconds.
                        if (age in -5_000L..20_000L) return DetectionSample(true, 4, "browser-call")
                        if (age > 86_400_000L) Files.deleteIfExists(marker)
                    } catch (_: NoSuchFileException) {
                        // This host disconnected after the directory listing.
                    }
                }
            }
        } catch (_: NoSuchFileException) {
            // The browser extension has not been used yet.
        } catch (_: IOException) {
            return DetectionSample(false, 0, "browser-probe-unavailable", probeSucceeded = false)
        } catch (_: java.nio.file.DirectoryIteratorException) {
            return DetectionSample(false, 0, "browser-probe-unavailable", probeSucceeded = false)
        }
        return DetectionSample(false, 1, "browser-idle")
    }
}
