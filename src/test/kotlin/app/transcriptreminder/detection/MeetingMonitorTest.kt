package app.transcriptreminder.detection

import kotlin.test.Test
import kotlin.test.assertEquals
import app.transcriptreminder.model.DetectionSample

class MeetingMonitorTest {
    private val active = DetectionSample(true, 4, "in-call")
    private val idle = DetectionSample(false, 0, "idle")
    private val unavailable = DetectionSample(false, 0, "mac-accessibility-required", probeSucceeded = false)

    @Test fun browserCanStartAndEndWithNativePermissionMissing() {
        val monitor = MeetingMonitor(3)
        monitor.accept(0, unavailable)
        monitor.accept(1, unavailable)
        assertEquals(DetectionEvent.NONE, monitor.accept(2, active).event)
        assertEquals(DetectionEvent.MEETING_STARTED, monitor.accept(2, active).event)
        repeat(2) { assertEquals(DetectionEvent.NONE, monitor.accept(2, idle).event) }
        val end = monitor.accept(2, idle)
        assertEquals(DetectionEvent.MEETING_ENDED, end.event)
        assertEquals("mac-accessibility-required", end.reasonCode)
    }

    @Test fun unrelatedSourcesDoNotCompleteOrCancelTeamsDebounce() {
        val monitor = MeetingMonitor(3)
        monitor.accept(0, active)
        assertEquals(DetectionEvent.NONE, monitor.accept(1, active).event)
        assertEquals(DetectionEvent.NONE, monitor.accept(2, idle).event)
        assertEquals(DetectionEvent.MEETING_STARTED, monitor.accept(0, active).event)
        repeat(5) {
            assertEquals(DetectionEvent.NONE, monitor.accept(1, idle).event)
            assertEquals(DetectionEvent.NONE, monitor.accept(0, unavailable).event)
        }
        repeat(2) { assertEquals(DetectionEvent.NONE, monitor.accept(0, idle).event) }
        assertEquals(DetectionEvent.MEETING_ENDED, monitor.accept(0, idle).event)
    }

    @Test fun aSecondVerifiedSourceGetsItsOwnReminderWhenFirstMeetingEnds() {
        val monitor = MeetingMonitor(2)
        monitor.accept(0, active)
        monitor.accept(0, active)
        repeat(2) { assertEquals(DetectionEvent.NONE, monitor.accept(1, active).event) }
        repeat(2) { assertEquals(DetectionEvent.NONE, monitor.accept(0, idle).event) }
        assertEquals(DetectionEvent.MEETING_STARTED, monitor.accept(0, idle).event)
        assertEquals(DetectionEvent.NONE, monitor.accept(1, active).event)
    }
}
