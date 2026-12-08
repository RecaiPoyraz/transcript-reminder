package app.transcriptreminder.detection

import app.transcriptreminder.model.DetectionSample

class UnsupportedDetector : MeetingDetector {
    override fun sample() = DetectionSample(false, 0, "unsupported-platform")
}
