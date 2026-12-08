package app.transcriptreminder.detection

import app.transcriptreminder.model.DetectionSample

enum class DetectionEvent { NONE, MEETING_STARTED, MEETING_ENDED }

class DetectionStateMachine(
    private val positiveThreshold: Int = 2,
    private val negativeThreshold: Int = 3,
) {
    private var positives = 0
    private var negatives = 0
    var meetingActive: Boolean = false
        private set

    fun accept(sample: DetectionSample): DetectionEvent {
        if (!sample.probeSucceeded) {
            positives = 0
            negatives = 0
            return DetectionEvent.NONE
        }
        if (sample.active) {
            positives++
            negatives = 0
            if (!meetingActive && positives >= positiveThreshold) {
                meetingActive = true
                positives = 0
                return DetectionEvent.MEETING_STARTED
            }
        } else {
            negatives++
            positives = 0
            if (meetingActive && negatives >= negativeThreshold) {
                meetingActive = false
                negatives = 0
                return DetectionEvent.MEETING_ENDED
            }
        }
        return DetectionEvent.NONE
    }
}
