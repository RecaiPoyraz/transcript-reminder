package app.transcriptreminder.detection

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MacZoomDetectorTest {
    @Test fun recognizesEnglishAndSwedishZoomMeetingToolbars() {
        val guest = ZoomWindowControls()
        assertFalse(guest.observe("", listOf("Mute my audio (⌘⇧A)")))
        assertFalse(guest.observe("", listOf("Participants (3)")))
        assertTrue(guest.observe("", listOf("Leave Meeting")))

        val host = ZoomWindowControls()
        assertFalse(host.observe("", listOf("Avsluta")))
        assertFalse(host.observe("", listOf("Dela skärm")))
        assertTrue(host.observe("", listOf("Stoppa video, kameran är på")))
    }

    @Test fun homeWaitingRoomAndSettingsDoNotCountAsMeetings() {
        val home = listOf("New Meeting", "Join", "Schedule", "Share Screen")
        val lobby = listOf("Leave", "Start Video", "Join Audio", "Test Speaker and Microphone")
        val settings = listOf("Audio", "Video", "Share", "End of settings")
        for (window in listOf(home, lobby, settings)) {
            val controls = ZoomWindowControls()
            window.forEach { assertFalse(controls.observe("", listOf(it))) }
        }
    }

    @Test fun canQueryZoomOnMacWithoutRequestingPermission() {
        if (!System.getProperty("os.name").startsWith("Mac")) return
        val sample = MacZoomDetector().sample()
        assertTrue(sample.reasonCode in setOf("mac-accessibility-required", "zoom-no-call-controls", "mac-zoom-not-found", "zoom-call-controls"))
    }
}
