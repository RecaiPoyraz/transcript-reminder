package app.transcriptreminder.detection

import app.transcriptreminder.model.DetectionSample

class SimulatedDetector : MeetingDetector {
    private var samples = 0
    override fun sample(): DetectionSample {
        samples++
        val active = samples in 2..120
        return DetectionSample(active, if (active) 6 else 0, if (active) "simulated-meeting" else "simulated-idle")
    }
}
