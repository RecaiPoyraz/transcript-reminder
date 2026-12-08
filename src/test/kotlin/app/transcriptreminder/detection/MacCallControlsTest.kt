package app.transcriptreminder.detection

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MacCallControlsTest {
    @Test fun recognizesCallControlsInEnglishAndSwedish() {
        assertTrue(MacCallControls.isLeave("hangup-button", emptyList()))
        assertTrue(MacCallControls.isLeave("", listOf("Lämna (⌘⇧H)")))
        assertTrue(MacCallControls.isMedia("", listOf("Stäng av mikrofonen")))
        assertTrue(MacCallControls.isMedia("camera-button", emptyList()))
    }

    @Test fun joinControlsAreNotEvidenceOfAnOngoingCall() {
        assertFalse(MacCallControls.isLeave("join-button", listOf("Anslut nu", "Join now")))
    }

    @Test fun matchesExplicitMeetingTitlesWithoutMatchingChatOrCalendar() {
        assertTrue(MacCallControls.isMeetingTitle("Möte nu | Microsoft Teams"))
        assertTrue(MacCallControls.isMeetingTitle("Meeting with Alex – Microsoft Teams"))
        assertFalse(MacCallControls.isMeetingTitle("Chat | Meeting notes | Microsoft Teams"))
        assertFalse(MacCallControls.isMeetingTitle("Calendar | Microsoft Teams"))
        assertFalse(MacCallControls.isMeetingTitle("Join meeting | Microsoft Teams"))
        assertTrue(MacCallControls.isJoin("prejoin-join-button", emptyList()))
    }

    @Test fun teamsStillRequiresLeaveAndMediaControlsInOneWindow() {
        val chat = TeamsWindowControls()
        assertFalse(chat.observe("camera-button", emptyList()))
        val meeting = TeamsWindowControls()
        assertFalse(meeting.observe("hangup-button", emptyList()))
        assertTrue(meeting.observe("microphone-button", emptyList()))
        val lobby = TeamsWindowControls()
        assertFalse(lobby.observe("join-now-button", emptyList()))
        assertTrue(lobby.hasJoinButton)
    }

    @Test fun canQueryMacAccessibilityWithoutRequestingPermission() {
        if (!System.getProperty("os.name").startsWith("Mac")) return
        val sample = MacTeamsDetector().sample()
        assertTrue(sample.reasonCode in setOf("mac-accessibility-required", "teams-no-call-controls", "mac-teams-not-found"))
    }
}
