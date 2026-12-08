package app.transcriptreminder.detection

import java.nio.file.Files
import java.nio.file.attribute.FileTime
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BrowserMeetingDetectorTest {
    @Test
    fun onlyFreshBrowserSessionsCountAndOneDisconnectedBrowserDoesNotClearAnother() {
        val temp = Files.createTempDirectory("browser-sessions")
        try {
            var now = 123_000_000L
            val detector = BrowserMeetingDetector(temp) { now }
            val chrome = temp.resolve("session-123.active")
            val edge = temp.resolve("session-456.active")
            assertFalse(detector.sample().active)
            for (file in listOf(chrome, edge)) {
                Files.writeString(file, "1")
                Files.setLastModifiedTime(file, FileTime.fromMillis(now))
            }
            Files.delete(chrome)
            assertTrue(detector.sample().active)
            now += 20_001
            assertFalse(detector.sample().active)
            now += 86_400_000
            detector.sample()
            assertFalse(Files.exists(edge))
        } finally {
            temp.toFile().deleteRecursively()
        }
    }
}
