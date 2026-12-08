package app.transcriptreminder.detection

import kotlin.test.*
import app.transcriptreminder.model.DetectionSample

class DetectionStateMachineTest {
    @Test fun debouncesStartAndEnd() {
        val m = DetectionStateMachine(2, 3)
        assertEquals(DetectionEvent.NONE, m.accept(DetectionSample(true, 6, "p")))
        assertEquals(DetectionEvent.MEETING_STARTED, m.accept(DetectionSample(true, 6, "p")))
        assertEquals(DetectionEvent.NONE, m.accept(DetectionSample(false, 0, "n")))
        assertEquals(DetectionEvent.NONE, m.accept(DetectionSample(false, 0, "n")))
        assertEquals(DetectionEvent.MEETING_ENDED, m.accept(DetectionSample(false, 0, "n")))
    }
    @Test fun doesNotDuplicateStart() {
        val m = DetectionStateMachine(2, 2)
        m.accept(DetectionSample(true, 6, "p"))
        assertEquals(DetectionEvent.MEETING_STARTED, m.accept(DetectionSample(true, 6, "p")))
        repeat(5) { assertEquals(DetectionEvent.NONE, m.accept(DetectionSample(true, 6, "p"))) }
    }

    @Test fun failedProbeDoesNotEndMeeting() {
        val machine = DetectionStateMachine(1, 2)
        val active = DetectionSample(true, 6, "meeting")
        val absent = DetectionSample(false, 0, "absent")
        val failed = DetectionSample(false, 0, "timeout", probeSucceeded = false)

        assertEquals(DetectionEvent.MEETING_STARTED, machine.accept(active))
        assertEquals(DetectionEvent.NONE, machine.accept(absent))
        repeat(3) { assertEquals(DetectionEvent.NONE, machine.accept(failed)) }
        assertTrue(machine.meetingActive)
        assertEquals(DetectionEvent.NONE, machine.accept(absent))
        assertEquals(DetectionEvent.MEETING_ENDED, machine.accept(absent))
    }

    @Test fun meetingTermMustNotBePartOfAnotherWord() {
        assertFalse(TeamsEvidence.score("ms-teams.exe", "Chat | Callie | Microsoft Teams").active)
        assertFalse(TeamsEvidence.score("ms-teams.exe", "Chat | Samtalsstatistik | Microsoft Teams").active)
        assertTrue(TeamsEvidence.score("ms-teams.exe", "Teams-möte").active)
        assertTrue(TeamsEvidence.score("ms-teams.exe", "Microsoft Teams Meeting").active)
    }
}
