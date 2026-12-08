package app.transcriptreminder.detection

import app.transcriptreminder.model.DetectionSample

interface MeetingDetector {
    fun sample(): DetectionSample
}
