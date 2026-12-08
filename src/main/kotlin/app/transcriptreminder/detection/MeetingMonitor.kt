package app.transcriptreminder.detection

import app.transcriptreminder.model.DetectionSample

internal data class MeetingObservation(val event: DetectionEvent, val reasonCode: String)

/** Each platform probe polls independently. A failed or slow probe must not block other sources. */
internal class MeetingMonitor(sourceCount: Int) {
    private val machines = List(sourceCount) { DetectionStateMachine() }
    private val latest = arrayOfNulls<DetectionSample>(sourceCount)
    private var selected: Int? = null

    fun accept(source: Int, sample: DetectionSample): MeetingObservation {
        latest[source] = sample
        machines[source].accept(sample)
        val previous = selected
        val currentStillActive = previous != null && machines[previous].meetingActive
        // Keep a meeting selected through a short gap or a failed probe. A newly verified
        // call can take over if the selected source has become unavailable.
        val next = if (currentStillActive && latest[previous]!!.probeSucceeded) previous else {
            machines.indices.firstOrNull {
                machines[it].meetingActive && latest[it]?.let { s -> s.probeSucceeded && s.active } == true
            } ?: previous.takeIf { currentStillActive }
        }
        selected = next
        val event = when {
            previous == next -> DetectionEvent.NONE
            next == null -> DetectionEvent.MEETING_ENDED
            else -> DetectionEvent.MEETING_STARTED
        }
        // While idle, prefer the existing platform diagnostic (including Mac Accessibility).
        val reason = next?.let { latest[it] } ?: latest.firstOrNull { it != null } ?: sample
        return MeetingObservation(event, reason.reasonCode)
    }
}
